package com.example.data.repository

import android.graphics.Bitmap
import android.net.Uri
import com.example.data.ai.AiRepository
import com.example.data.local.CategoryEntity
import com.example.data.local.CategorySeedData
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionReferenceCrossRef
import com.example.data.local.JsonCodec
import com.example.data.local.ReferenceEntity
import com.example.data.local.ThreadVaultDatabase
import com.example.data.media.ImageProcessor
import com.example.data.media.ProcessedImageMetadata
import com.example.data.model.CategoryGroup
import com.example.data.model.DetectedGarmentItem
import com.example.data.model.ImportQueueItem
import com.example.data.model.ManufacturingNotes
import com.example.data.model.ReferenceStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.util.UUID

class ReferenceRepository(
    private val db: ThreadVaultDatabase,
    private val imageProcessor: ImageProcessor,
    private val aiRepository: AiRepository,
    private val prefsRepo: com.example.data.local.PreferencesRepository
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val analysisSemaphore = Semaphore(2) // Smooth batch queue without freezing UI

    private val _importQueue = MutableStateFlow<List<ImportQueueItem>>(emptyList())
    val importQueue: StateFlow<List<ImportQueueItem>> = _importQueue.asStateFlow()

    val isLiveGeminiConnected: Boolean get() = aiRepository.isLiveGeminiConnected

    val allReferences: Flow<List<ReferenceEntity>> = db.referenceDao().observeAllReferences()
    val favorites: Flow<List<ReferenceEntity>> = db.referenceDao().observeFavorites()
    val inboxReferences: Flow<List<ReferenceEntity>> = db.referenceDao().observeInbox()
    val recentlyViewed: Flow<List<ReferenceEntity>> = db.referenceDao().observeRecentlyViewed()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeCategories()
    val collections: Flow<List<CollectionEntity>> = db.collectionDao().observeCollections()
    val collectionCrossRefs: Flow<List<CollectionReferenceCrossRef>> = db.collectionDao().observeAllCrossRefs()

    init {
        repoScope.launch {
            if (db.categoryDao().countCategories() == 0) {
                db.categoryDao().upsertCategories(CategorySeedData.defaultCategories())
            }
        }
    }

    fun observeReference(id: String): Flow<ReferenceEntity?> = db.referenceDao().observeReference(id)
    fun observeCollection(id: String): Flow<CollectionEntity?> = db.collectionDao().observeCollection(id)
    fun observeReferencesInCollection(collectionId: String): Flow<List<ReferenceEntity>> =
        db.collectionDao().observeReferencesInCollection(collectionId)
    fun observeCollectionIdsForReference(referenceId: String): Flow<List<String>> =
        db.collectionDao().observeCollectionIdsForReference(referenceId)

    fun enqueueUriImports(uris: List<Uri>, fromInboxShare: Boolean, sourceHint: String? = null) {
        if (uris.isEmpty()) return
        val newItems = uris.mapIndexed { idx, uri ->
            ImportQueueItem(
                fileName = uri.lastPathSegment ?: "import_${idx + 1}",
                sourceUriString = uri.toString(),
                status = ReferenceStatus.UPLOADED,
                isFromInboxShare = fromInboxShare
            )
        }
        _importQueue.update { newItems + it }

        repoScope.launch {
            val prefs = prefsRepo.preferences.first()
            newItems.forEach { item ->
                launch {
                    analysisSemaphore.withPermit {
                        processQueueItem(
                            queueItem = item,
                            uri = Uri.parse(item.sourceUriString),
                            autoAnalyze = prefs.autoAnalyzeOnImport,
                            sendToInbox = fromInboxShare || prefs.sendUploadsToInbox,
                            dupThreshold = prefs.duplicateWarnThresholdPercent,
                            sourceHint = sourceHint
                        )
                    }
                }
            }
        }
    }

    fun enqueueBitmapPaste(bitmap: Bitmap, nameHint: String = "pasted_reference.png") {
        val queueItem = ImportQueueItem(
            fileName = nameHint,
            sourceUriString = "clipboard://${UUID.randomUUID()}",
            status = ReferenceStatus.UPLOADED,
            isFromInboxShare = true
        )
        _importQueue.update { listOf(queueItem) + it }
        repoScope.launch {
            val prefs = prefsRepo.preferences.first()
            try {
                val meta = imageProcessor.importFromBitmap(bitmap, nameHint)
                handleProcessedImport(
                    queueItem = queueItem,
                    meta = meta,
                    autoAnalyze = prefs.autoAnalyzeOnImport,
                    sendToInbox = true,
                    dupThreshold = prefs.duplicateWarnThresholdPercent,
                    sourceHint = "Clipboard"
                )
            } catch (e: Exception) {
                updateQueueStatus(queueItem.id, ReferenceStatus.FAILED, error = e.localizedMessage)
            }
        }
    }

    private suspend fun processQueueItem(
        queueItem: ImportQueueItem,
        uri: Uri,
        autoAnalyze: Boolean,
        sendToInbox: Boolean,
        dupThreshold: Int,
        sourceHint: String?
    ) {
        try {
            val meta = imageProcessor.importFromUri(uri)
            handleProcessedImport(queueItem, meta, autoAnalyze, sendToInbox, dupThreshold, sourceHint)
        } catch (e: Exception) {
            updateQueueStatus(queueItem.id, ReferenceStatus.FAILED, error = e.localizedMessage ?: "Import failed")
        }
    }

    private suspend fun handleProcessedImport(
        queueItem: ImportQueueItem,
        meta: ProcessedImageMetadata,
        autoAnalyze: Boolean,
        sendToInbox: Boolean,
        dupThreshold: Int,
        sourceHint: String?
    ) {
        val existing = db.referenceDao().getAllReferencesOnce()
        val dupMatch = imageProcessor.findBestDuplicate(
            sha256 = meta.sha256Hash,
            dHash = meta.perceptualDHash,
            histogram = meta.colorHistogram,
            existing = existing,
            thresholdPercent = dupThreshold
        )

        val initialEntity = ReferenceEntity(
            id = meta.id,
            title = meta.originalFileName.substringBeforeLast('.').ifBlank { "Untitled Reference" },
            originalFileName = meta.originalFileName,
            imagePath = meta.imagePath,
            thumbnailPath = meta.thumbnailPath,
            sha256Hash = meta.sha256Hash,
            perceptualDHash = meta.perceptualDHash,
            colorHistogramJson = JsonCodec.encodeFloatList(meta.colorHistogram),
            imageWidth = meta.width,
            imageHeight = meta.height,
            fileSizeBytes = meta.fileSizeBytes,
            status = if (autoAnalyze) ReferenceStatus.WAITING_FOR_ANALYSIS else ReferenceStatus.READY_FOR_REVIEW,
            colorPaletteJson = JsonCodec.encodeStringList(meta.dominantColorsHex),
            isInboxItem = sendToInbox,
            sourcePlatform = sourceHint
        )
        db.referenceDao().upsertReference(initialEntity)

        _importQueue.update { list ->
            list.map {
                if (it.id == queueItem.id) it.copy(
                    fileName = meta.originalFileName,
                    referenceId = meta.id,
                    thumbnailPath = meta.thumbnailPath,
                    status = initialEntity.status,
                    duplicateMatch = dupMatch
                ) else it
            }
        }

        if (autoAnalyze) {
            analyzeReferenceInternal(meta.id, queueItem.id, sourceHint)
        }
    }

    suspend fun analyzeReference(referenceId: String, sourceHint: String? = null) {
        analyzeReferenceInternal(referenceId, queueId = null, sourceHint = sourceHint)
    }

    private suspend fun analyzeReferenceInternal(
        referenceId: String,
        queueId: String?,
        sourceHint: String?
    ) {
        val ref = db.referenceDao().getReferenceById(referenceId) ?: return
        db.referenceDao().upsertReference(ref.copy(status = ReferenceStatus.ANALYSING, errorMessage = null))
        if (queueId != null) updateQueueStatus(queueId, ReferenceStatus.ANALYSING)

        try {
            val bitmap = imageProcessor.decodeForAnalysis(ref.imagePath)
                ?: error("Could not decode image for analysis")
            val cats = db.categoryDao().getCategoriesOnce()
            val result = try {
                aiRepository.analyzeClothingImage(
                    bitmap = bitmap,
                    fileName = ref.originalFileName,
                    sourceHint = sourceHint ?: ref.sourcePlatform,
                    categories = cats
                )
            } finally {
                bitmap.recycle()
            }

            val updated = ref.copy(
                title = result.suggestedTitle,
                description = result.shortDescription,
                status = ReferenceStatus.READY_FOR_REVIEW,
                subjectType = result.imageType,
                mainCategory = result.mainGarmentCategory,
                subcategoriesJson = JsonCodec.encodeStringList(result.subcategories),
                designCategoriesJson = JsonCodec.encodeStringList(result.designCategories),
                tagsJson = JsonCodec.encodeStringList(result.tags),
                colorPaletteJson = JsonCodec.encodeStringList(result.colorPaletteHex),
                garmentCharacteristicsJson = JsonCodec.encodeGarmentCharacteristics(result.garmentCharacteristics),
                ocrDataJson = JsonCodec.encodeOcrData(result.ocrData),
                detectedItemsJson = JsonCodec.encodeDetectedItems(result.detectedItems),
                sourcePlatform = result.sourcePlatform ?: ref.sourcePlatform,
                confidenceScore = result.confidenceScore,
                uncertainFieldsJson = JsonCodec.encodeStringList(result.uncertainFields),
                isSampleAi = result.isSampleAnalysis,
                updatedAt = System.currentTimeMillis()
            )
            db.referenceDao().upsertReference(updated)
            if (queueId != null) updateQueueStatus(queueId, ReferenceStatus.READY_FOR_REVIEW)
        } catch (e: Exception) {
            db.referenceDao().upsertReference(
                ref.copy(status = ReferenceStatus.FAILED, errorMessage = e.localizedMessage)
            )
            if (queueId != null) {
                updateQueueStatus(queueId, ReferenceStatus.FAILED, error = e.localizedMessage)
            }
        }
    }

    fun retryQueueItem(queueItem: ImportQueueItem) {
        if (queueItem.referenceId != null) {
            repoScope.launch {
                analyzeReferenceInternal(queueItem.referenceId, queueItem.id, null)
            }
        } else if (!queueItem.sourceUriString.startsWith("clipboard://")) {
            enqueueUriImports(listOf(Uri.parse(queueItem.sourceUriString)), queueItem.isFromInboxShare)
            removeQueueItem(queueItem.id)
        }
    }

    fun removeQueueItem(queueId: String) {
        _importQueue.update { list -> list.filterNot { it.id == queueId } }
    }

    suspend fun approveAndSaveReference(updated: ReferenceEntity) {
        val saved = updated.copy(
            status = ReferenceStatus.SAVED,
            isInboxItem = false,
            updatedAt = System.currentTimeMillis()
        )
        db.referenceDao().upsertReference(saved)
        _importQueue.update { list ->
            list.map { if (it.referenceId == saved.id) it.copy(status = ReferenceStatus.SAVED) else it }
        }
    }

    suspend fun bulkApproveReferences(ids: List<String>) {
        ids.forEach { id ->
            db.referenceDao().getReferenceById(id)?.let { ref ->
                approveAndSaveReference(ref)
            }
        }
    }

    suspend fun createCroppedGarmentReference(
        parent: ReferenceEntity,
        item: DetectedGarmentItem
    ): ReferenceEntity {
        val meta = imageProcessor.cropFromExisting(
            sourceImagePath = parent.sourceImagePath ?: parent.imagePath,
            leftNorm = item.cropLeft,
            topNorm = item.cropTop,
            rightNorm = item.cropRight,
            bottomNorm = item.cropBottom,
            labelHint = item.label
        )
        val child = ReferenceEntity(
            id = meta.id,
            title = item.label,
            description = item.description,
            originalFileName = meta.originalFileName,
            imagePath = meta.imagePath,
            thumbnailPath = meta.thumbnailPath,
            sourceImagePath = parent.sourceImagePath ?: parent.imagePath,
            sha256Hash = meta.sha256Hash,
            perceptualDHash = meta.perceptualDHash,
            colorHistogramJson = JsonCodec.encodeFloatList(meta.colorHistogram),
            imageWidth = meta.width,
            imageHeight = meta.height,
            fileSizeBytes = meta.fileSizeBytes,
            status = ReferenceStatus.SAVED,
            mainCategory = item.categoryName,
            subcategoriesJson = JsonCodec.encodeStringList(listOfNotNull(item.subcategoryName)),
            tagsJson = JsonCodec.encodeStringList(listOfNotNull(item.categoryName, item.fit, item.color)),
            colorPaletteJson = JsonCodec.encodeStringList(meta.dominantColorsHex),
            isSampleAi = parent.isSampleAi,
            isInboxItem = false
        )
        db.referenceDao().upsertReference(child)
        return child
    }

    suspend fun duplicateReference(referenceId: String): ReferenceEntity? {
        val orig = db.referenceDao().getReferenceById(referenceId) ?: return null
        val newId = UUID.randomUUID().toString()
        val copy = orig.copy(
            id = newId,
            title = "${orig.title} (Copy)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        db.referenceDao().upsertReference(copy)
        return copy
    }

    suspend fun deleteReference(referenceId: String) {
        val ref = db.referenceDao().getReferenceById(referenceId)
        db.referenceDao().deleteReferenceById(referenceId)
        if (ref != null) {
            val allRemaining = db.referenceDao().getAllReferencesOnce()
            val pathInUse = allRemaining.any { it.imagePath == ref.imagePath || it.sourceImagePath == ref.imagePath }
            if (!pathInUse) {
                File(ref.imagePath).delete()
            }
            File(ref.thumbnailPath).delete()
        }
        _importQueue.update { list -> list.filterNot { it.referenceId == referenceId } }
    }

    suspend fun toggleFavorite(id: String, current: Boolean) = db.referenceDao().setFavorite(id, !current)

    suspend fun markViewed(id: String) = db.referenceDao().markViewed(id)

    suspend fun updateManufacturingNotes(id: String, notes: ManufacturingNotes, personalNotes: String) {
        val ref = db.referenceDao().getReferenceById(id) ?: return
        db.referenceDao().upsertReference(
            ref.copy(
                manufacturingNotesJson = JsonCodec.encodeManufacturingNotes(notes),
                personalNotes = personalNotes,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun findRelatedVisualReferences(target: ReferenceEntity, limit: Int = 8): List<Pair<ReferenceEntity, Int>> {
        val all = db.referenceDao().getAllReferencesOnce()
        val targetTags = JsonCodec.decodeStringList(target.tagsJson).map { it.lowercase() }.toSet()
        return all.filter { it.id != target.id }
            .map { other ->
                val visSim = imageProcessor.visualSimilarityScore(target, other)
                val otherTags = JsonCodec.decodeStringList(other.tagsJson).map { it.lowercase() }.toSet()
                val tagBoost = if (targetTags.isNotEmpty() && otherTags.isNotEmpty()) {
                    targetTags.intersect(otherTags).size.toFloat() / targetTags.size.coerceAtLeast(1)
                } else 0f
                val catBoost = if (target.mainCategory != null && target.mainCategory == other.mainCategory) 0.15f else 0f
                val score = ((visSim * 0.65f + tagBoost * 0.2f + catBoost) * 100).toInt().coerceIn(0, 100)
                other to score
            }
            .sortedByDescending { it.second }
            .take(limit)
    }

    suspend fun smartSearch(
        queryText: String,
        similarToReferenceId: String? = null
    ): List<Pair<ReferenceEntity, Int>> {
        val all = db.referenceDao().getAllReferencesOnce()
        val cats = db.categoryDao().getCategoriesOnce().map { it.name }
        val parsed = if (queryText.isNotBlank()) aiRepository.parseNaturalLanguageSearch(queryText, cats) else null
        val anchor = similarToReferenceId?.let { db.referenceDao().getReferenceById(it) }

        return all.mapNotNull { ref ->
            if (anchor != null && ref.id == anchor.id) return@mapNotNull null
            var score = 0f

            if (parsed != null) {
                val haystack = buildString {
                    append(ref.title).append(' ')
                    append(ref.description).append(' ')
                    append(ref.mainCategory.orEmpty()).append(' ')
                    append(ref.subcategoriesJson).append(' ')
                    append(ref.designCategoriesJson).append(' ')
                    append(ref.tagsJson).append(' ')
                    append(ref.garmentCharacteristicsJson).append(' ')
                    append(ref.ocrDataJson).append(' ')
                    append(ref.personalNotes).append(' ')
                    append(ref.manufacturingNotesJson)
                }.lowercase()

                val kwHits = parsed.keywords.count { haystack.contains(it) }
                if (kwHits == 0 && anchor == null) return@mapNotNull null
                score += (kwHits.toFloat() / parsed.keywords.size.coerceAtLeast(1)) * 65f

                if (parsed.garmentTypes.any { it.equals(ref.mainCategory, true) || haystack.contains(it.lowercase()) }) {
                    score += 20f
                }
                if (parsed.colors.any { haystack.contains(it) }) score += 10f
                if (parsed.fits.any { haystack.contains(it) }) score += 10f
            }

            if (anchor != null) {
                score += imageProcessor.visualSimilarityScore(anchor, ref) * 100f
            }

            ref to score.toInt().coerceIn(1, 100)
        }.sortedByDescending { it.second }
    }

    // Categories CRUD
    suspend fun createCategory(name: String, group: CategoryGroup, parentId: String? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val maxSort = db.categoryDao().getCategoriesOnce().maxOfOrNull { it.sortOrder } ?: 0
        db.categoryDao().upsertCategory(
            CategoryEntity(
                name = clean,
                group = group,
                parentId = parentId,
                sortOrder = maxSort + 1,
                isCustom = true
            )
        )
    }

    suspend fun renameCategory(category: CategoryEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        db.categoryDao().upsertCategory(
            category.copy(name = clean, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun moveCategoryOrder(category: CategoryEntity, delta: Int) {
        val sameGroup = db.categoryDao().getCategoriesOnce()
            .filter { it.group == category.group }
            .sortedBy { it.sortOrder }
            .toMutableList()
        val idx = sameGroup.indexOfFirst { it.id == category.id }
        val targetIdx = (idx + delta).coerceIn(0, sameGroup.lastIndex)
        if (idx < 0 || idx == targetIdx) return
        val moved = sameGroup.removeAt(idx)
        sameGroup.add(targetIdx, moved)
        val reindexed = sameGroup.mapIndexed { index, cat ->
            cat.copy(sortOrder = index, updatedAt = System.currentTimeMillis())
        }
        db.categoryDao().upsertCategories(reindexed)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        db.categoryDao().deleteCategoryById(category.id)
    }

    // Collections CRUD
    suspend fun createCollection(name: String, description: String, notes: String = ""): CollectionEntity {
        val col = CollectionEntity(
            name = name.trim(),
            description = description.trim(),
            notes = notes.trim()
        )
        db.collectionDao().upsertCollection(col)
        return col
    }

    suspend fun updateCollection(collection: CollectionEntity) {
        db.collectionDao().upsertCollection(collection.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteCollection(collectionId: String) {
        db.collectionDao().deleteCollectionById(collectionId)
    }

    suspend fun setReferenceCollections(referenceId: String, selectedCollectionIds: Set<String>) {
        val allCols = db.collectionDao().getCollectionsOnce()
        allCols.forEach { col ->
            if (col.id in selectedCollectionIds) {
                db.collectionDao().addReferenceToCollection(CollectionReferenceCrossRef(col.id, referenceId))
                if (col.coverReferenceId == null) {
                    db.collectionDao().upsertCollection(col.copy(coverReferenceId = referenceId, updatedAt = System.currentTimeMillis()))
                }
            } else {
                db.collectionDao().removeReferenceFromCollection(col.id, referenceId)
            }
        }
    }

    suspend fun addReferenceToCollection(collectionId: String, referenceId: String) {
        db.collectionDao().addReferenceToCollection(CollectionReferenceCrossRef(collectionId, referenceId))
        db.collectionDao().getCollectionsOnce().firstOrNull { it.id == collectionId }?.let { col ->
            if (col.coverReferenceId == null) {
                db.collectionDao().upsertCollection(col.copy(coverReferenceId = referenceId, updatedAt = System.currentTimeMillis()))
            }
        }
    }

    suspend fun removeReferenceFromCollection(collectionId: String, referenceId: String) {
        db.collectionDao().removeReferenceFromCollection(collectionId, referenceId)
    }

    fun getStorageStats(): Pair<Long, Int> = imageProcessor.computeStorageStats()

    private fun updateQueueStatus(queueId: String, status: ReferenceStatus, error: String? = null) {
        _importQueue.update { list ->
            list.map {
                if (it.id == queueId) it.copy(status = status, errorMessage = error) else it
            }
        }
    }
}
