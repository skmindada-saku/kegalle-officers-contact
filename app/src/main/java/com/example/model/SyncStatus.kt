package com.example.model

enum class CloudSyncStatus {
  SYNCING,
  SYNCED,
  PENDING_WRITES,
  OFFLINE_CACHE,
  ERROR,
}

/**
 * Resolves the genuine Firestore synchronization state without falsely claiming "Synced"
 * for cached, offline, pending-write, or errored states.
 */
fun resolveCloudSyncStatus(
  isOnline: Boolean,
  isFromCache: Boolean,
  hasPendingWrites: Boolean,
  hasSyncError: Boolean = false,
): CloudSyncStatus {
  return when {
    hasSyncError -> CloudSyncStatus.ERROR
    hasPendingWrites -> CloudSyncStatus.PENDING_WRITES
    !isOnline -> CloudSyncStatus.OFFLINE_CACHE
    isFromCache -> CloudSyncStatus.SYNCING
    else -> CloudSyncStatus.SYNCED
  }
}

sealed interface ContactsUiState {
  data object Loading : ContactsUiState

  data class Ready(
    val contacts: List<OfficerContact>,
    val syncStatus: CloudSyncStatus,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean,
    val isOnline: Boolean,
    val lastSuccessfulSyncMillis: Long? = null,
    val errorBanner: String? = null,
  ) : ContactsUiState {
    val isServerConfirmedSync: Boolean
      get() =
        syncStatus == CloudSyncStatus.SYNCED &&
          isOnline &&
          !isFromCache &&
          !hasPendingWrites &&
          errorBanner.isNullOrBlank()
  }

  data class Error(val message: String) : ContactsUiState
}
