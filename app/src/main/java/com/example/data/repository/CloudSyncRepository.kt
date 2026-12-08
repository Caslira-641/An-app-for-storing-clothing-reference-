package com.example.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CloudSyncState(
    val isConfigured: Boolean = false,
    val accountEmail: String? = null,
    val lastSyncedAt: Long? = null,
    val pendingUploads: Int = 0,
    val statusMessage: String = "Local-first mode active. Enable Firebase Auth, Firestore & Storage in a future release for multi-device sync."
)

/**
 * Future Phase 4 Cloud Sync abstraction.
 * Designed around UUID primary keys, updatedAt timestamps, and SyncStatus fields
 * already stored on every local Room entity.
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>
    suspend fun syncPendingChanges(): Result<Int>
    suspend fun pullRemoteLibrary(): Result<Int>
}

class LocalOnlyCloudSyncRepository : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncPendingChanges(): Result<Int> =
        Result.failure(IllegalStateException("Cloud sync is not configured in local-first mode."))

    override suspend fun pullRemoteLibrary(): Result<Int> =
        Result.failure(IllegalStateException("Cloud sync is not configured in local-first mode."))
}
