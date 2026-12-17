package com.example.data

import android.content.Context
import com.example.R
import com.example.config.LanguageManager
import com.example.csv.CsvBatchPayload
import com.example.csv.CsvImportProgress
import com.example.csv.ParsedCsvRow
import com.example.model.OfficerContact
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class ContactsSnapshot(
  val contacts: List<OfficerContact>,
  val isFromCache: Boolean,
  val hasPendingWrites: Boolean,
  val serverConfirmedAtMillis: Long? = null,
  val syncErrorMessage: String? = null,
)

data class PreparedImportPlan(
  val batches: List<List<CsvBatchPayload>>,
  val preservedMobileCount: Int,
)

class ContactsRepository(
  private val firestore: FirebaseFirestore,
  private val networkMonitor: NetworkMonitor,
  context: Context? = null,
) {
  private val appContext = context?.applicationContext
  private val officersCollection = firestore.collection(OfficerContact.COLLECTION_OFFICERS)

  private fun str(resId: Int, fallback: String): String {
    return appContext?.let { LanguageManager.getString(it, resId) } ?: fallback
  }

  fun observeContacts(uid: String): Flow<ContactsSnapshot> {
    require(uid.isNotBlank()) { "Authenticated UID is required to observe contacts." }
    return callbackFlow {
      var lastEmitted: ContactsSnapshot? = null
      val registration =
        officersCollection.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
          if (error != null) {
            val existing = lastEmitted
            if (existing != null && error.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              trySend(
                existing.copy(
                  isFromCache = true,
                  syncErrorMessage = mapFirestoreError(error),
                )
              )
              close()
            } else {
              close(error)
            }
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val items =
              snapshot.documents
                .mapNotNull { doc ->
                  doc.toObject(OfficerContact::class.java)?.copy(id = doc.id)
                }
                .sortedBy { it.displayName.lowercase(Locale.ROOT) }
            val isFromCache = snapshot.metadata.isFromCache
            val hasPendingWrites = snapshot.metadata.hasPendingWrites()
            val confirmedAt =
              if (!isFromCache && !hasPendingWrites) System.currentTimeMillis() else null
            val emitted =
              ContactsSnapshot(
                contacts = items,
                isFromCache = isFromCache,
                hasPendingWrites = hasPendingWrites,
                serverConfirmedAtMillis = confirmedAt,
                syncErrorMessage = null,
              )
            lastEmitted = emitted
            trySend(emitted)
          }
        }
      awaitClose { registration.remove() }
    }
  }

  suspend fun addContact(uid: String, displayName: String, mobileNumber: String): Result<Unit> {
    if (uid.isBlank()) {
      return Result.failure(IllegalStateException(str(R.string.error_not_authorized, "Not authorized.")))
    }
    val cleanName = displayName.trim()
    val cleanMobile = mobileNumber.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(
        IllegalArgumentException(str(R.string.error_name_required, "Display name is required."))
      )
    }
    if (cleanName.length > 200) {
      return Result.failure(
        IllegalArgumentException(str(R.string.error_name_too_long, "Name must be under 200 characters."))
      )
    }
    if (cleanMobile.length > 40) {
      return Result.failure(
        IllegalArgumentException(str(R.string.error_mobile_too_long, "Mobile number must be under 40 characters."))
      )
    }

    return try {
      val payload =
        mapOf(
          OfficerContact.FIELD_DISPLAY_NAME to cleanName,
          OfficerContact.FIELD_MOBILE_NUMBER to cleanMobile,
        )
      officersCollection.document().set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapFirestoreError(e), e))
    }
  }

  suspend fun updateContact(
    uid: String,
    contactId: String,
    displayName: String,
    mobileNumber: String,
  ): Result<Unit> {
    if (uid.isBlank()) {
      return Result.failure(IllegalStateException(str(R.string.error_not_authorized, "Not authorized.")))
    }
    if (contactId.isBlank()) {
      return Result.failure(
        IllegalArgumentException(str(R.string.contact_invalid_id, "Invalid Contact ID."))
      )
    }
    val cleanName = displayName.trim()
    val cleanMobile = mobileNumber.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(
        IllegalArgumentException(str(R.string.error_name_required, "Display name is required."))
      )
    }
    if (cleanName.length > 200) {
      return Result.failure(
        IllegalArgumentException(str(R.string.error_name_too_long, "Name must be under 200 characters."))
      )
    }
    if (cleanMobile.length > 40) {
      return Result.failure(
        IllegalArgumentException(str(R.string.error_mobile_too_long, "Mobile number must be under 40 characters."))
      )
    }

    return try {
      val payload =
        mapOf(
          OfficerContact.FIELD_DISPLAY_NAME to cleanName,
          OfficerContact.FIELD_MOBILE_NUMBER to cleanMobile,
        )
      officersCollection.document(contactId).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapFirestoreError(e), e))
    }
  }

  suspend fun fetchRegisteredUsersCount(isAdmin: Boolean): Result<Int> {
    if (!isAdmin) {
      return Result.failure(
        SecurityException(str(R.string.admin_only_stats_error, "Administrator privileges required."))
      )
    }
    return try {
      val snapshot =
        firestore.collection(UserProfile.COLLECTION_USER_PROFILES).get().await()
      Result.success(snapshot.size())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapFirestoreError(e), e))
    }
  }

  suspend fun importCsvRecords(
    uid: String,
    validRows: List<ParsedCsvRow>,
    existingContacts: List<OfficerContact>,
    onProgress: (CsvImportProgress) -> Unit,
  ): CsvImportProgress {
    if (uid.isBlank()) {
      return CsvImportProgress(
        isImporting = false,
        errorMessage = str(R.string.error_not_authorized, "Not authorized."),
      )
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return CsvImportProgress(
        isImporting = false,
        errorMessage = str(R.string.csv_requires_internet, "Internet connection is required for CSV import."),
      )
    }

    val latestContacts =
      try {
        officersCollection.get().await().documents.mapNotNull { doc ->
          doc.toObject(OfficerContact::class.java)?.copy(id = doc.id)
        }
      } catch (_: Exception) {
        existingContacts
      }

    val plan = prepareImportPlan(validRows, latestContacts)
    return executeBatches(
      batches = plan.batches,
      totalRecords = validRows.size,
      preservedMobileCount = plan.preservedMobileCount,
      onProgress = onProgress,
    )
  }

  suspend fun retryFailedImportBatches(
    uid: String,
    previousProgress: CsvImportProgress,
    onProgress: (CsvImportProgress) -> Unit,
  ): CsvImportProgress {
    if (uid.isBlank()) {
      return previousProgress.copy(
        isImporting = false,
        errorMessage = str(R.string.error_not_authorized, "Not authorized."),
      )
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return previousProgress.copy(
        isImporting = false,
        errorMessage = str(R.string.error_check_internet, "Check your internet connection."),
      )
    }
    return executeBatches(
      batches = previousProgress.failedBatches,
      totalRecords = previousProgress.totalToImport,
      preservedMobileCount = previousProgress.preservedMobileCount,
      baseProcessed = previousProgress.processedCount,
      baseImported = previousProgress.importedCount,
      onProgress = onProgress,
    )
  }

  private suspend fun executeBatches(
    batches: List<List<CsvBatchPayload>>,
    totalRecords: Int,
    preservedMobileCount: Int,
    baseProcessed: Int = 0,
    baseImported: Int = 0,
    onProgress: (CsvImportProgress) -> Unit,
  ): CsvImportProgress {
    var processed = baseProcessed
    var imported = baseImported
    var completedBatchCount = 0
    val failed = mutableListOf<List<CsvBatchPayload>>()
    var lastError: String? = null

    val initial =
      CsvImportProgress(
        isImporting = true,
        totalToImport = totalRecords,
        processedCount = processed,
        importedCount = imported,
        preservedMobileCount = preservedMobileCount,
        completedBatches = 0,
        totalBatches = batches.size,
      )
    onProgress(initial)

    for (batchItems in batches) {
      if (!networkMonitor.isCurrentlyOnline()) {
        failed.add(batchItems)
        lastError = str(R.string.csv_interrupted_offline, "Internet connection was lost during import.")
        continue
      }

      try {
        val batch = firestore.batch()
        for (item in batchItems) {
          val docRef = officersCollection.document(item.docId)
          val map =
            mapOf(
              OfficerContact.FIELD_DISPLAY_NAME to item.displayName,
              OfficerContact.FIELD_MOBILE_NUMBER to item.mobileNumber,
            )
          batch.set(docRef, map)
        }
        batch.commit().await()
        imported += batchItems.size
        processed += batchItems.size
        completedBatchCount++
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        failed.add(batchItems)
        lastError = mapFirestoreError(e)
      }

      onProgress(
        CsvImportProgress(
          isImporting = true,
          totalToImport = totalRecords,
          processedCount = processed,
          importedCount = imported,
          preservedMobileCount = preservedMobileCount,
          completedBatches = completedBatchCount,
          totalBatches = batches.size,
          failedBatches = failed.toList(),
          errorMessage = lastError,
        )
      )
    }

    val finalState =
      CsvImportProgress(
        isImporting = false,
        totalToImport = totalRecords,
        processedCount = processed,
        importedCount = imported,
        preservedMobileCount = preservedMobileCount,
        completedBatches = completedBatchCount,
        totalBatches = batches.size,
        failedBatches = failed.toList(),
        errorMessage = lastError,
        isCompleted = failed.isEmpty(),
      )
    onProgress(finalState)
    return finalState
  }

  private fun mapFirestoreError(error: Exception): String {
    return when (error) {
      is FirebaseFirestoreException -> {
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            str(R.string.error_permission_denied, "Permission denied.")
          FirebaseFirestoreException.Code.UNAVAILABLE ->
            str(R.string.error_check_internet, "Check your internet connection.")
          else -> error.localizedMessage ?: str(R.string.contact_save_failed, "Failed to save contact.")
        }
      }
      else -> error.localizedMessage ?: str(R.string.contact_save_failed, "Failed to save contact.")
    }
  }

  companion object {
    const val FIRESTORE_SAFE_BATCH_SIZE = 400

    fun prepareImportPlan(
      validRows: List<ParsedCsvRow>,
      existingContacts: List<OfficerContact>,
      batchSize: Int = FIRESTORE_SAFE_BATCH_SIZE,
    ): PreparedImportPlan {
      require(batchSize in 1..499) { "Batch size must be < 500 for Firestore limits." }
      val byId = existingContacts.associateBy { it.id }
      val byNormalizedName =
        existingContacts.associateBy { OfficerContact.normalizeNameKey(it.displayName) }

      var preservedCount = 0
      val payloads =
        validRows.map { row ->
          val cleanName = row.displayName.trim()
          val cleanIncomingMobile = row.mobileNumber.trim()
          val deterministicId = OfficerContact.deterministicImportId(cleanName)
          val existing =
            byId[deterministicId] ?: byNormalizedName[OfficerContact.normalizeNameKey(cleanName)]

          val targetId = existing?.id?.takeIf { it.isNotBlank() } ?: deterministicId
          val resolvedMobile =
            if (cleanIncomingMobile.isEmpty() && existing != null && existing.mobileNumber.isNotBlank()) {
              preservedCount++
              existing.mobileNumber
            } else {
              cleanIncomingMobile
            }

          CsvBatchPayload(
            docId = targetId,
            displayName = cleanName,
            mobileNumber = resolvedMobile,
          )
        }

      return PreparedImportPlan(
        batches = payloads.chunked(batchSize),
        preservedMobileCount = preservedCount,
      )
    }
  }
}
