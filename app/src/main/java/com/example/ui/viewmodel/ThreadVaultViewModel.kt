package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.RestoreSummary
import com.example.data.local.CategoryEntity
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionReferenceCrossRef
import com.example.data.local.JsonCodec
import com.example.data.local.PreferencesRepository
import com.example.data.local.ReferenceEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.CategoryGroup
import com.example.data.model.DetectedGarmentItem
import com.example.data.model.GalleryLayoutMode
import com.example.data.model.ImportQueueItem
import com.example.data.model.ManufacturingNotes
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.CloudSyncState
import com.example.data.repository.ReferenceRepository
import com.example.di.AppContainer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GalleryFilterState(
    val garmentType: String? = null,
    val fit: String? = null,
    val color: String? = null,
    val pattern: String? = null,
    val designStyle: String? = null,
    val neckline: String? = null,
    val sleeveType: String? = null,
    val source: String? = null,
    val favoritesOnly: Boolean = false,
    val sortNewestFirst: Boolean = true
) {
    val activeCount: Int
        get() = listOfNotNull(
            garmentType, fit, color, pattern, designStyle, neckline, sleeveType, source
        ).size + if (favoritesOnly) 1 else 0
}

data class SearchUiState(
    val query: String = "",
    val similarAnchorId: String? = null,
    val isSearching: Boolean = false,
    val results: List<Pair<ReferenceEntity, Int>> = emptyList(),
    val hasRunSearch: Boolean = false
)

class ThreadVaultViewModel(
    private val repo: ReferenceRepository,
    private val prefsRepo: PreferencesRepository,
    private val cloudSyncRepo: CloudSyncRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPreferences()
    )

    val allReferences: StateFlow<List<ReferenceEntity>> = repo.allReferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val favorites: StateFlow<List<ReferenceEntity>> = repo.favorites.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val inboxReferences: StateFlow<List<ReferenceEntity>> = repo.inboxReferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val recentlyViewed: StateFlow<List<ReferenceEntity>> = repo.recentlyViewed.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val categories: StateFlow<List<CategoryEntity>> = repo.categories.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val collections: StateFlow<List<CollectionEntity>> = repo.collections.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val collectionCrossRefs: StateFlow<List<CollectionReferenceCrossRef>> = repo.collectionCrossRefs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val importQueue: StateFlow<List<ImportQueueItem>> = repo.importQueue
    val cloudSyncState: StateFlow<CloudSyncState> = cloudSyncRepo.syncState
    val isLiveGeminiConnected: Boolean get() = repo.isLiveGeminiConnected

    private val _filterState = MutableStateFlow(GalleryFilterState())
    val filterState: StateFlow<GalleryFilterState> = _filterState.asStateFlow()

    val filteredReferences: StateFlow<List<ReferenceEntity>> = combine(
        allReferences,
        _filterState
    ) { refs, filter ->
        applyFilters(refs, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun postBanner(msg: String) {
        _statusBanner.value = msg
    }

    // Imports
    fun importUris(uris: List<Uri>, fromInboxShare: Boolean, sourceHint: String? = null) {
        repo.enqueueUriImports(uris, fromInboxShare, sourceHint)
        if (uris.isNotEmpty()) {
            _statusBanner.value = "Queued ${uris.size} image(s) for processing"
        }
    }

    fun importClipboardBitmap(bitmap: Bitmap) {
        repo.enqueueBitmapPaste(bitmap)
        _statusBanner.value = "Pasted image from clipboard"
    }

    fun retryQueueItem(item: ImportQueueItem) = repo.retryQueueItem(item)
    fun removeQueueItem(queueId: String) = repo.removeQueueItem(queueId)

    fun analyzeReference(id: String) {
        viewModelScope.launch { repo.analyzeReference(id) }
    }

    fun approveAndSave(ref: ReferenceEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repo.approveAndSaveReference(ref)
            _statusBanner.value = "Saved \"${ref.title}\" to Archive"
            onSaved()
        }
    }

    fun bulkApprove(ids: List<String>) {
        viewModelScope.launch {
            repo.bulkApproveReferences(ids)
            _statusBanner.value = "Approved ${ids.size} reference(s)"
        }
    }

    fun splitMultiGarmentItems(
        parent: ReferenceEntity,
        items: List<DetectedGarmentItem>,
        alsoKeepOutfit: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            items.forEach { item ->
                repo.createCroppedGarmentReference(parent, item)
            }
            if (alsoKeepOutfit) {
                repo.approveAndSaveReference(parent)
            }
            _statusBanner.value = "Created ${items.size} individual garment reference(s)"
            onComplete()
        }
    }

    fun observeReference(id: String): Flow<ReferenceEntity?> = repo.observeReference(id)
    fun observeCollection(id: String): Flow<CollectionEntity?> = repo.observeCollection(id)
    fun observeReferencesInCollection(collectionId: String): Flow<List<ReferenceEntity>> =
        repo.observeReferencesInCollection(collectionId)
    fun observeCollectionIdsForReference(refId: String): Flow<List<String>> =
        repo.observeCollectionIdsForReference(refId)

    fun markViewed(id: String) {
        viewModelScope.launch { repo.markViewed(id) }
    }

    fun toggleFavorite(ref: ReferenceEntity) {
        viewModelScope.launch { repo.toggleFavorite(ref.id, ref.isFavorite) }
    }

    fun duplicateReference(id: String, onDuplicated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val copy = repo.duplicateReference(id)
            if (copy != null) {
                _statusBanner.value = "Created duplicate reference"
                onDuplicated(copy.id)
            }
        }
    }

    fun deleteReference(id: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteReference(id)
            _statusBanner.value = "Reference deleted"
            onDeleted()
        }
    }

    fun saveManufacturingNotes(id: String, notes: ManufacturingNotes, personalNotes: String) {
        viewModelScope.launch {
            repo.updateManufacturingNotes(id, notes, personalNotes)
            _statusBanner.value = "Development notes updated"
        }
    }

    suspend fun loadRelatedReferences(ref: ReferenceEntity): List<Pair<ReferenceEntity, Int>> =
        repo.findRelatedVisualReferences(ref)

    // Filters
    fun updateFilter(transform: (GalleryFilterState) -> GalleryFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun clearFilters() {
        _filterState.value = GalleryFilterState()
    }

    // Search
    fun updateSearchQuery(q: String) {
        _searchState.value = _searchState.value.copy(query = q)
    }

    fun runSmartSearch(query: String = _searchState.value.query, similarAnchorId: String? = null) {
        viewModelScope.launch {
            _searchState.value = _searchState.value.copy(
                query = query,
                similarAnchorId = similarAnchorId,
                isSearching = true
            )
            val hits = repo.smartSearch(queryText = query, similarToReferenceId = similarAnchorId)
            _searchState.value = _searchState.value.copy(
                isSearching = false,
                results = hits,
                hasRunSearch = true
            )
        }
    }

    // Categories
    fun createCategory(name: String, group: CategoryGroup, parentId: String? = null) {
        viewModelScope.launch { repo.createCategory(name, group, parentId) }
    }

    fun renameCategory(category: CategoryEntity, newName: String) {
        viewModelScope.launch { repo.renameCategory(category, newName) }
    }

    fun moveCategory(category: CategoryEntity, delta: Int) {
        viewModelScope.launch { repo.moveCategoryOrder(category, delta) }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch { repo.deleteCategory(category) }
    }

    // Collections
    fun createCollection(name: String, description: String, notes: String = "") {
        viewModelScope.launch {
            repo.createCollection(name, description, notes)
            _statusBanner.value = "Collection \"$name\" created"
        }
    }

    fun updateCollection(collection: CollectionEntity) {
        viewModelScope.launch { repo.updateCollection(collection) }
    }

    fun deleteCollection(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteCollection(id)
            onDone()
        }
    }

    fun setReferenceCollections(referenceId: String, collectionIds: Set<String>) {
        viewModelScope.launch {
            repo.setReferenceCollections(referenceId, collectionIds)
            _statusBanner.value = "Collections updated"
        }
    }

    fun removeFromCollection(collectionId: String, referenceId: String) {
        viewModelScope.launch { repo.removeReferenceFromCollection(collectionId, referenceId) }
    }

    // Settings & Preferences
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAutoAnalyze(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoAnalyze(enabled) }
    fun setSendToInbox(enabled: Boolean) = viewModelScope.launch { prefsRepo.setSendToInbox(enabled) }
    fun setGridColumns(cols: Int) = viewModelScope.launch { prefsRepo.setGridColumns(cols) }
    fun setGalleryLayout(mode: GalleryLayoutMode) = viewModelScope.launch { prefsRepo.setGalleryLayout(mode) }
    fun setDuplicateThreshold(percent: Int) = viewModelScope.launch { prefsRepo.setDuplicateThreshold(percent) }

    fun getStorageStats(): Pair<Long, Int> = repo.getStorageStats()

    // Backup & Restore
    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportMetadataJsonToUri(uri)
                .onSuccess { count -> _statusBanner.value = "Exported metadata JSON ($count references)" }
                .onFailure { _statusBanner.value = "JSON export failed: ${it.localizedMessage}" }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportCsvToUri(uri)
                .onSuccess { count -> _statusBanner.value = "Exported CSV ($count references)" }
                .onFailure { _statusBanner.value = "CSV export failed: ${it.localizedMessage}" }
        }
    }

    fun exportFullZip(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportFullZipBackupToUri(uri)
                .onSuccess { count -> _statusBanner.value = "Exported full ZIP archive ($count references + originals)" }
                .onFailure { _statusBanner.value = "ZIP backup failed: ${it.localizedMessage}" }
        }
    }

    fun restoreFullZip(uri: Uri, onRestored: (RestoreSummary) -> Unit = {}) {
        viewModelScope.launch {
            backupManager.restoreFromZipUri(uri)
                .onSuccess { summary ->
                    _statusBanner.value = "Restored ${summary.referencesRestored} refs & ${summary.collectionsRestored} collections"
                    onRestored(summary)
                }
                .onFailure { _statusBanner.value = "Restore failed: ${it.localizedMessage}" }
        }
    }

    private fun applyFilters(refs: List<ReferenceEntity>, f: GalleryFilterState): List<ReferenceEntity> {
        val filtered = refs.filter { ref ->
            if (f.favoritesOnly && !ref.isFavorite) return@filter false
            val chars = JsonCodec.decodeGarmentCharacteristics(ref.garmentCharacteristicsJson)
            val tags = JsonCodec.decodeStringList(ref.tagsJson)
            val subs = JsonCodec.decodeStringList(ref.subcategoriesJson)
            val designs = JsonCodec.decodeStringList(ref.designCategoriesJson)

            if (f.garmentType != null) {
                val matchesCat = ref.mainCategory.equals(f.garmentType, true) ||
                    subs.any { it.equals(f.garmentType, true) } ||
                    chars.garmentType.equals(f.garmentType, true)
                if (!matchesCat) return@filter false
            }
            if (f.fit != null) {
                val hasFit = (chars.fitSilhouette?.contains(f.fit, true) == true) ||
                    subs.any { it.contains(f.fit, true) } ||
                    tags.any { it.contains(f.fit, true) }
                if (!hasFit) return@filter false
            }
            if (f.color != null) {
                val hasColor = (chars.mainColor?.contains(f.color, true) == true) ||
                    chars.secondaryColors.any { it.contains(f.color, true) } ||
                    tags.any { it.contains(f.color, true) }
                if (!hasColor) return@filter false
            }
            if (f.pattern != null && !(chars.visiblePatterns?.contains(f.pattern, true) == true || tags.any { it.contains(f.pattern, true) })) {
                return@filter false
            }
            if (f.designStyle != null && designs.none { it.equals(f.designStyle, true) }) {
                return@filter false
            }
            if (f.neckline != null && !(chars.neckline?.contains(f.neckline, true) == true || chars.collarType?.contains(f.neckline, true) == true)) {
                return@filter false
            }
            if (f.sleeveType != null && !(chars.sleeveStyle?.contains(f.sleeveType, true) == true)) {
                return@filter false
            }
            if (f.source != null && !(ref.sourcePlatform?.contains(f.source, true) == true)) {
                return@filter false
            }
            true
        }
        return if (f.sortNewestFirst) filtered.sortedByDescending { it.createdAt }
        else filtered.sortedBy { it.createdAt }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ThreadVaultViewModel(
                repo = container.referenceRepository,
                prefsRepo = container.preferencesRepository,
                cloudSyncRepo = container.cloudSyncRepository,
                backupManager = container.backupManager
            ) as T
        }
    }
}
