package com.example.ui.viewmodel

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.config.LanguageManager
import com.example.csv.CsvImportProgress
import com.example.csv.CsvParseResult
import com.example.csv.CsvPreviewSummary
import com.example.csv.OfficerCsvParser
import com.example.data.ContactsRepository
import com.example.data.NetworkMonitor
import com.example.model.CloudSyncStatus
import com.example.model.ContactsUiState
import com.example.model.CsvImportAuditSummary
import com.example.model.OfficerContact
import com.example.model.resolveCloudSyncStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ContactFormState(
  val isVisible: Boolean = false,
  val editingContact: OfficerContact? = null,
  val isSaving: Boolean = false,
  val errorMessage: String? = null,
)

class ContactsViewModel(
  private val uid: String,
  private val repository: ContactsRepository,
  private val networkMonitor: NetworkMonitor,
  appContext: Context? = null,
) : ViewModel() {

  private val appCtx = appContext?.applicationContext
  private val adminAuditPrefs =
    appCtx?.getSharedPreferences(ADMIN_AUDIT_PREFS, Context.MODE_PRIVATE)
  private val syncPrefs =
    appCtx?.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)

  private fun str(resId: Int, fallback: String): String {
    return appCtx?.let { LanguageManager.getString(it, resId) } ?: fallback
  }

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _formState = MutableStateFlow(ContactFormState())
  val formState: StateFlow<ContactFormState> = _formState.asStateFlow()

  private val _csvParseResult = MutableStateFlow<CsvParseResult?>(null)
  val csvParseResult: StateFlow<CsvParseResult?> = _csvParseResult.asStateFlow()

  private val _isParsingCsv = MutableStateFlow(false)
  val isParsingCsv: StateFlow<Boolean> = _isParsingCsv.asStateFlow()

  private val _csvImportProgress = MutableStateFlow(CsvImportProgress())
  val csvImportProgress: StateFlow<CsvImportProgress> = _csvImportProgress.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _registeredUsersCount = MutableStateFlow<Int?>(null)
  val registeredUsersCount: StateFlow<Int?> = _registeredUsersCount.asStateFlow()

  private val _lastCsvImportSummary = MutableStateFlow<CsvImportAuditSummary?>(loadLastImportSummary())
  val lastCsvImportSummary: StateFlow<CsvImportAuditSummary?> = _lastCsvImportSummary.asStateFlow()

  private val _lastSuccessfulSyncMillis = MutableStateFlow(loadLastSuccessfulSyncMillis())
  private var lastReadyState: ContactsUiState.Ready? = null

  val contactsState: StateFlow<ContactsUiState> =
    combine(repository.observeContacts(uid), networkMonitor.isOnline) { snapshot, online ->
        val status =
          resolveCloudSyncStatus(
            isOnline = online,
            isFromCache = snapshot.isFromCache,
            hasPendingWrites = snapshot.hasPendingWrites,
            hasSyncError = !snapshot.syncErrorMessage.isNullOrBlank(),
          )
        if (status == CloudSyncStatus.SYNCED) {
          val confirmedAt = snapshot.serverConfirmedAtMillis ?: System.currentTimeMillis()
          saveLastSuccessfulSyncMillis(confirmedAt)
        }
        val ready =
          ContactsUiState.Ready(
            contacts = snapshot.contacts,
            syncStatus = status,
            isFromCache = snapshot.isFromCache,
            hasPendingWrites = snapshot.hasPendingWrites,
            isOnline = online,
            lastSuccessfulSyncMillis = _lastSuccessfulSyncMillis.value,
            errorBanner = snapshot.syncErrorMessage,
          )
        lastReadyState = ready
        ready as ContactsUiState
      }
      .catch { error ->
        val firestoreException =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (error is CancellationException && firestoreException == null) {
          throw error
        }
        val msg =
          when (firestoreException?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
              str(
                R.string.contacts_load_permission_error,
                "Permission denied — verify your email address before reading contacts.",
              )
            FirebaseFirestoreException.Code.UNAVAILABLE ->
              str(R.string.error_check_internet, "Check your internet connection.")
            else ->
              error.localizedMessage
                ?: str(R.string.contacts_load_failed, "Unable to load contacts.")
          }
        val cachedReady = lastReadyState
        if (cachedReady != null && firestoreException?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
          emit(
            cachedReady.copy(
              syncStatus = CloudSyncStatus.ERROR,
              isOnline = networkMonitor.isCurrentlyOnline(),
              errorBanner = msg,
            )
          )
        } else {
          emit(ContactsUiState.Error(msg))
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ContactsUiState.Loading,
      )

  val filteredContacts: StateFlow<List<OfficerContact>> =
    combine(contactsState, _searchQuery) { state, query ->
        val list = (state as? ContactsUiState.Ready)?.contacts.orEmpty()
        if (query.isBlank()) list else list.filter { it.matchesQuery(query) }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun openAddContact(isAdmin: Boolean) {
    if (!isAdmin) {
      _actionMessage.value =
        str(R.string.admin_only_add_error, "Only administrators can add contacts.")
      return
    }
    _formState.value = ContactFormState(isVisible = true, editingContact = null)
  }

  fun openEditContact(isAdmin: Boolean, contact: OfficerContact) {
    if (!isAdmin) {
      _actionMessage.value =
        str(R.string.admin_only_edit_error, "Only administrators can edit contacts.")
      return
    }
    _formState.value = ContactFormState(isVisible = true, editingContact = contact)
  }

  fun dismissContactForm() {
    if (!_formState.value.isSaving) {
      _formState.value = ContactFormState()
    }
  }

  fun saveContact(isAdmin: Boolean, displayName: String, mobileNumber: String) {
    if (!isAdmin) {
      _formState.value = ContactFormState()
      _actionMessage.value =
        str(R.string.admin_only_save_error, "Administrator privileges are required.")
      return
    }
    val current = _formState.value
    if (current.isSaving) return
    val cleanName = displayName.trim()
    if (cleanName.isEmpty()) {
      _formState.value =
        current.copy(
          errorMessage = str(R.string.error_name_required, "Rank, Reg.No and Name are required.")
        )
      return
    }

    viewModelScope.launch {
      _formState.value = current.copy(isSaving = true, errorMessage = null)
      val editing = current.editingContact
      val result =
        if (editing == null) {
          repository.addContact(uid, cleanName, mobileNumber.trim())
        } else {
          repository.updateContact(uid, editing.id, cleanName, mobileNumber.trim())
        }

      result
        .onSuccess {
          _formState.value = ContactFormState()
          _actionMessage.value =
            if (editing == null) {
              if (networkMonitor.isCurrentlyOnline()) {
                str(R.string.contact_added_online, "Contact saved to Cloud.")
              } else {
                str(R.string.contact_added_offline, "Saved locally (will sync when online).")
              }
            } else {
              if (networkMonitor.isCurrentlyOnline()) {
                str(R.string.contact_updated_online, "Contact updated.")
              } else {
                str(R.string.contact_updated_offline, "Updated locally (will sync when online).")
              }
            }
        }
        .onFailure { err ->
          _formState.value =
            _formState.value.copy(
              isSaving = false,
              errorMessage =
                err.message ?: str(R.string.contact_save_failed, "Failed to save contact."),
            )
        }
    }
  }

  fun refreshAdminStats(isAdmin: Boolean) {
    if (!isAdmin) {
      _registeredUsersCount.value = null
      return
    }
    viewModelScope.launch {
      repository
        .fetchRegisteredUsersCount(isAdmin = true)
        .onSuccess { count -> _registeredUsersCount.value = count }
    }
  }

  fun parseCsvFromUri(contentResolver: ContentResolver, uri: Uri) {
    viewModelScope.launch {
      _isParsingCsv.value = true
      _csvImportProgress.value = CsvImportProgress()
      val result =
        withContext(Dispatchers.IO) {
          try {
            contentResolver.openInputStream(uri)?.use { stream ->
              OfficerCsvParser.parse(stream)
            }
              ?: CsvParseResult.Error(
                message = str(R.string.csv_open_failed, "Unable to open selected CSV file."),
                messageResId = R.string.csv_open_failed,
              )
          } catch (e: Exception) {
            val fallback = str(R.string.csv_read_failed, "Failed to read CSV file.")
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
            CsvParseResult.Error(
              message = if (detail != null) "$fallback ($detail)" else fallback
            )
          }
        }
      _csvParseResult.value = result
      _isParsingCsv.value = false
    }
  }

  fun startCsvImport(isAdmin: Boolean, summary: CsvPreviewSummary) {
    if (!isAdmin) {
      _actionMessage.value =
        str(R.string.admin_only_csv_error, "Only administrators can perform CSV imports.")
      return
    }
    if (_csvImportProgress.value.isImporting) return
    val existing = (contactsState.value as? ContactsUiState.Ready)?.contacts.orEmpty()
    viewModelScope.launch {
      val finalProgress =
        repository.importCsvRecords(
          uid = uid,
          validRows = summary.validRecords,
          existingContacts = existing,
        ) { progress ->
          _csvImportProgress.value = progress
        }
      _csvImportProgress.value = finalProgress
      if (finalProgress.importedCount > 0) {
        saveLastImportSummary(
          CsvImportAuditSummary(
            timestampMillis = System.currentTimeMillis(),
            totalRows = summary.totalRows,
            importedCount = finalProgress.importedCount,
            preservedMobileCount = finalProgress.preservedMobileCount,
          )
        )
      }
    }
  }

  fun retryFailedCsvBatches(isAdmin: Boolean) {
    if (!isAdmin) return
    val current = _csvImportProgress.value
    if (current.isImporting || current.failedBatches.isEmpty()) return
    viewModelScope.launch {
      val finalProgress =
        repository.retryFailedImportBatches(uid, current) { progress ->
          _csvImportProgress.value = progress
        }
      _csvImportProgress.value = finalProgress
    }
  }

  fun resetCsvState() {
    if (!_csvImportProgress.value.isImporting) {
      _csvParseResult.value = null
      _csvImportProgress.value = CsvImportProgress()
    }
  }

  fun clearActionMessage() {
    _actionMessage.value = null
  }

  private fun saveLastImportSummary(summary: CsvImportAuditSummary) {
    _lastCsvImportSummary.value = summary
    adminAuditPrefs
      ?.edit()
      ?.putLong(KEY_LAST_CSV_TS, summary.timestampMillis)
      ?.putInt(KEY_LAST_CSV_TOTAL, summary.totalRows)
      ?.putInt(KEY_LAST_CSV_IMPORTED, summary.importedCount)
      ?.putInt(KEY_LAST_CSV_PRESERVED, summary.preservedMobileCount)
      ?.apply()
  }

  private fun loadLastImportSummary(): CsvImportAuditSummary? {
    val prefs = adminAuditPrefs ?: return null
    val ts = prefs.getLong(KEY_LAST_CSV_TS, 0L)
    if (ts <= 0L) return null
    return CsvImportAuditSummary(
      timestampMillis = ts,
      totalRows = prefs.getInt(KEY_LAST_CSV_TOTAL, 0),
      importedCount = prefs.getInt(KEY_LAST_CSV_IMPORTED, 0),
      preservedMobileCount = prefs.getInt(KEY_LAST_CSV_PRESERVED, 0),
    )
  }

  private fun saveLastSuccessfulSyncMillis(ts: Long) {
    _lastSuccessfulSyncMillis.value = ts
    syncPrefs?.edit()?.putLong("${KEY_LAST_SYNC_PREFIX}_$uid", ts)?.apply()
  }

  private fun loadLastSuccessfulSyncMillis(): Long? {
    val prefs = syncPrefs ?: return null
    val ts = prefs.getLong("${KEY_LAST_SYNC_PREFIX}_$uid", 0L)
    return if (ts > 0L) ts else null
  }

  companion object {
    private const val ADMIN_AUDIT_PREFS = "kegalle_admin_audit"
    private const val KEY_LAST_CSV_TS = "last_csv_ts"
    private const val KEY_LAST_CSV_TOTAL = "last_csv_total"
    private const val KEY_LAST_CSV_IMPORTED = "last_csv_imported"
    private const val KEY_LAST_CSV_PRESERVED = "last_csv_preserved"
    private const val SYNC_PREFS = "kegalle_sync_state"
    private const val KEY_LAST_SYNC_PREFIX = "last_sync_ts"
  }
}
