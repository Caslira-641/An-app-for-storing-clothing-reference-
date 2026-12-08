package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.CategoryEntity
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionReferenceCrossRef
import com.example.data.local.ReferenceEntity
import com.example.data.local.ThreadVaultDatabase
import com.example.data.media.ImageProcessor
import com.example.data.model.CategoryGroup
import com.example.data.model.ImageSubjectType
import com.example.data.model.ReferenceStatus
import com.example.data.model.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class RestoreSummary(
    val referencesRestored: Int,
    val categoriesRestored: Int,
    val collectionsRestored: Int
)

class BackupManager(
    private val context: Context,
    private val db: ThreadVaultDatabase,
    private val imageProcessor: ImageProcessor
) {

    suspend fun exportMetadataJsonToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildArchiveJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Cannot write to selected location")
            db.referenceDao().getAllReferencesOnce().size
        }
    }

    suspend fun exportCsvToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val refs = db.referenceDao().getAllReferencesOnce()
            val sb = StringBuilder()
            sb.appendLine("id,title,main_category,subcategories,design_categories,tags,subject_type,favorite,source_platform,created_at")
            refs.forEach { r ->
                fun csv(s: String?): String = "\"${(s ?: "").replace("\"", "\"\"")}\""
                sb.appendLine(
                    listOf(
                        csv(r.id),
                        csv(r.title),
                        csv(r.mainCategory),
                        csv(r.subcategoriesJson),
                        csv(r.designCategoriesJson),
                        csv(r.tagsJson),
                        csv(r.subjectType.name),
                        r.isFavorite.toString(),
                        csv(r.sourcePlatform),
                        r.createdAt.toString()
                    ).joinToString(",")
                )
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Cannot write CSV file")
            refs.size
        }
    }

    suspend fun exportFullZipBackupToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val refs = db.referenceDao().getAllReferencesOnce()
            val json = buildArchiveJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                ZipOutputStream(BufferedOutputStream(out)).use { zip ->
                    zip.putNextEntry(ZipEntry("manifest.json"))
                    zip.write(json.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    val writtenPaths = mutableSetOf<String>()
                    refs.forEach { ref ->
                        val file = File(ref.imagePath)
                        if (file.exists() && writtenPaths.add(file.name)) {
                            zip.putNextEntry(ZipEntry("images/${file.name}"))
                            FileInputStream(file).use { input -> input.copyTo(zip) }
                            zip.closeEntry()
                        }
                        ref.sourceImagePath?.let { srcPath ->
                            val srcFile = File(srcPath)
                            if (srcFile.exists() && writtenPaths.add(srcFile.name)) {
                                zip.putNextEntry(ZipEntry("images/${srcFile.name}"))
                                FileInputStream(srcFile).use { input -> input.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                    }
                }
            } ?: error("Cannot open backup output stream")
            refs.size
        }
    }

    suspend fun restoreFromZipUri(uri: Uri): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val tempDir = File(context.cacheDir, "restore_${System.currentTimeMillis()}").apply { mkdirs() }
            var manifestJson: String? = null
            val restoredFiles = mutableMapOf<String, File>()

            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(BufferedInputStream(input)).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                if (entry.name == "manifest.json") {
                                    manifestJson = zip.readBytes().toString(Charsets.UTF_8)
                                } else if (entry.name.startsWith("images/")) {
                                    val fileName = File(entry.name).name
                                    val target = File(imageProcessor.referencesDir, fileName)
                                    FileOutputStream(target).use { out -> zip.copyTo(out) }
                                    restoredFiles[fileName] = target
                                }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                } ?: error("Unable to open backup file")

                val root = JSONObject(manifestJson ?: error("Backup archive missing manifest.json"))

                val categories = mutableListOf<CategoryEntity>()
                val catArr = root.optJSONArray("categories") ?: JSONArray()
                for (i in 0 until catArr.length()) {
                    val o = catArr.getJSONObject(i)
                    categories += CategoryEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        group = CategoryGroup.entries.firstOrNull { it.name == o.optString("group") }
                            ?: CategoryGroup.OTHER,
                        parentId = o.optString("parentId").takeIf { it.isNotBlank() && it != "null" },
                        sortOrder = o.optInt("sortOrder", i),
                        isCustom = o.optBoolean("isCustom", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }

                val collections = mutableListOf<CollectionEntity>()
                val colArr = root.optJSONArray("collections") ?: JSONArray()
                for (i in 0 until colArr.length()) {
                    val o = colArr.getJSONObject(i)
                    collections += CollectionEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        description = o.optString("description"),
                        notes = o.optString("notes"),
                        coverReferenceId = o.optString("coverReferenceId").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )
                }

                val refs = mutableListOf<ReferenceEntity>()
                val refArr = root.optJSONArray("references") ?: JSONArray()
                for (i in 0 until refArr.length()) {
                    val o = refArr.getJSONObject(i)
                    val id = o.getString("id")
                    val imageFileName = o.getString("imageFileName")
                    val restoredImg = restoredFiles[imageFileName]
                        ?: File(imageProcessor.referencesDir, imageFileName)
                    if (!restoredImg.exists()) continue

                    val meta = imageProcessor.processLocalFile(
                        id = id,
                        file = restoredImg,
                        originalFileName = o.optString("originalFileName", imageFileName)
                    )

                    val srcFileName = o.optString("sourceImageFileName").takeIf { it.isNotBlank() && it != "null" }
                    val restoredSrcPath = srcFileName?.let { restoredFiles[it]?.absolutePath }

                    refs += ReferenceEntity(
                        id = id,
                        title = o.getString("title"),
                        description = o.optString("description"),
                        originalFileName = meta.originalFileName,
                        imagePath = meta.imagePath,
                        thumbnailPath = meta.thumbnailPath,
                        sourceImagePath = restoredSrcPath,
                        sha256Hash = meta.sha256Hash,
                        perceptualDHash = meta.perceptualDHash,
                        colorHistogramJson = o.optString("colorHistogramJson", "[]"),
                        imageWidth = meta.width,
                        imageHeight = meta.height,
                        fileSizeBytes = meta.fileSizeBytes,
                        status = ReferenceStatus.entries.firstOrNull { it.name == o.optString("status") }
                            ?: ReferenceStatus.SAVED,
                        subjectType = ImageSubjectType.entries.firstOrNull { it.name == o.optString("subjectType") }
                            ?: ImageSubjectType.SINGLE_GARMENT,
                        mainCategory = o.optString("mainCategory").takeIf { it.isNotBlank() && it != "null" },
                        subcategoriesJson = o.optString("subcategoriesJson", "[]"),
                        designCategoriesJson = o.optString("designCategoriesJson", "[]"),
                        tagsJson = o.optString("tagsJson", "[]"),
                        colorPaletteJson = o.optString("colorPaletteJson", "[]"),
                        garmentCharacteristicsJson = o.optString("garmentCharacteristicsJson", "{}"),
                        ocrDataJson = o.optString("ocrDataJson", "{}"),
                        detectedItemsJson = o.optString("detectedItemsJson", "[]"),
                        manufacturingNotesJson = o.optString("manufacturingNotesJson", "{}"),
                        personalNotes = o.optString("personalNotes"),
                        sourcePlatform = o.optString("sourcePlatform").takeIf { it.isNotBlank() && it != "null" },
                        sourceUrl = o.optString("sourceUrl").takeIf { it.isNotBlank() && it != "null" },
                        confidenceScore = o.optDouble("confidenceScore", 0.0).toFloat(),
                        uncertainFieldsJson = o.optString("uncertainFieldsJson", "[]"),
                        isSampleAi = o.optBoolean("isSampleAi", true),
                        isFavorite = o.optBoolean("isFavorite", false),
                        isInboxItem = o.optBoolean("isInboxItem", false),
                        lastViewedAt = if (o.has("lastViewedAt") && !o.isNull("lastViewedAt")) o.getLong("lastViewedAt") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )
                }

                val crossRefs = mutableListOf<CollectionReferenceCrossRef>()
                val crArr = root.optJSONArray("collectionReferences") ?: JSONArray()
                for (i in 0 until crArr.length()) {
                    val o = crArr.getJSONObject(i)
                    crossRefs += CollectionReferenceCrossRef(
                        collectionId = o.getString("collectionId"),
                        referenceId = o.getString("referenceId"),
                        addedAt = o.optLong("addedAt", System.currentTimeMillis())
                    )
                }

                if (categories.isNotEmpty()) db.categoryDao().upsertCategories(categories)
                if (refs.isNotEmpty()) db.referenceDao().upsertReferences(refs)
                if (collections.isNotEmpty()) db.collectionDao().upsertCollections(collections)
                val validRefIds = db.referenceDao().getAllReferencesOnce().map { it.id }.toSet()
                val validColIds = db.collectionDao().getCollectionsOnce().map { it.id }.toSet()
                val filteredCrossRefs = crossRefs.filter {
                    it.referenceId in validRefIds && it.collectionId in validColIds
                }
                if (filteredCrossRefs.isNotEmpty()) db.collectionDao().addCrossRefs(filteredCrossRefs)

                RestoreSummary(
                    referencesRestored = refs.size,
                    categoriesRestored = categories.size,
                    collectionsRestored = collections.size
                )
            } finally {
                tempDir.deleteRecursively()
            }
        }
    }

    private suspend fun buildArchiveJson(): JSONObject {
        val refs = db.referenceDao().getAllReferencesOnce()
        val categories = db.categoryDao().getCategoriesOnce()
        val collections = db.collectionDao().getCollectionsOnce()
        val crossRefs = db.collectionDao().getAllCrossRefsOnce()

        return JSONObject().apply {
            put("schemaVersion", 1)
            put("app", "THREADVAULT")
            put("exportedAt", System.currentTimeMillis())

            put("categories", JSONArray().apply {
                categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("group", c.group.name)
                        putOpt("parentId", c.parentId)
                        put("sortOrder", c.sortOrder)
                        put("isCustom", c.isCustom)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })

            put("collections", JSONArray().apply {
                collections.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("description", c.description)
                        put("notes", c.notes)
                        putOpt("coverReferenceId", c.coverReferenceId)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })

            put("references", JSONArray().apply {
                refs.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("description", r.description)
                        put("originalFileName", r.originalFileName)
                        put("imageFileName", File(r.imagePath).name)
                        putOpt("sourceImageFileName", r.sourceImagePath?.let { File(it).name })
                        put("sha256Hash", r.sha256Hash)
                        put("perceptualDHash", r.perceptualDHash)
                        put("colorHistogramJson", r.colorHistogramJson)
                        put("imageWidth", r.imageWidth)
                        put("imageHeight", r.imageHeight)
                        put("fileSizeBytes", r.fileSizeBytes)
                        put("status", r.status.name)
                        put("subjectType", r.subjectType.name)
                        putOpt("mainCategory", r.mainCategory)
                        put("subcategoriesJson", r.subcategoriesJson)
                        put("designCategoriesJson", r.designCategoriesJson)
                        put("tagsJson", r.tagsJson)
                        put("colorPaletteJson", r.colorPaletteJson)
                        put("garmentCharacteristicsJson", r.garmentCharacteristicsJson)
                        put("ocrDataJson", r.ocrDataJson)
                        put("detectedItemsJson", r.detectedItemsJson)
                        put("manufacturingNotesJson", r.manufacturingNotesJson)
                        put("personalNotes", r.personalNotes)
                        putOpt("sourcePlatform", r.sourcePlatform)
                        putOpt("sourceUrl", r.sourceUrl)
                        put("confidenceScore", r.confidenceScore.toDouble())
                        put("uncertainFieldsJson", r.uncertainFieldsJson)
                        put("isSampleAi", r.isSampleAi)
                        put("isFavorite", r.isFavorite)
                        put("isInboxItem", r.isInboxItem)
                        putOpt("lastViewedAt", r.lastViewedAt)
                        put("createdAt", r.createdAt)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })

            put("collectionReferences", JSONArray().apply {
                crossRefs.forEach { cr ->
                    put(JSONObject().apply {
                        put("collectionId", cr.collectionId)
                        put("referenceId", cr.referenceId)
                        put("addedAt", cr.addedAt)
                    })
                }
            })
        }
    }
}
