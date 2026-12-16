package com.example.model

enum class CloudSyncStatus {
  SYNCING,
  SYNCED,
  PENDING_WRITES,
  OFFLINE_CACHE,
  ERROR,
}

sealed interface ContactsUiState {
  data object Loading : ContactsUiState

  data class Ready(
    val contacts: List<OfficerContact>,
    val syncStatus: CloudSyncStatus,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean,
    val isOnline: Boolean,
    val errorBanner: String? = null,
  ) : ContactsUiState

  data class Error(val message: String) : ContactsUiState
}
