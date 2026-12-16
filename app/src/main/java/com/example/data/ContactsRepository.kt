package com.example.data

import com.example.csv.CsvBatchPayload
import com.example.csv.CsvImportProgress
import com.example.csv.ParsedCsvRow
import com.example.model.OfficerContact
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
)

data class PreparedImportPlan(
  val batches: List<List<CsvBatchPayload>>,
  val preservedMobileCount: Int,
)

class ContactsRepository(
  private val firestore: FirebaseFirestore,
  private val networkMonitor: NetworkMonitor,
) {
  private val officersCollection = firestore.collection(OfficerContact.COLLECTION_OFFICERS)

  fun observeContacts(uid: String): Flow<ContactsSnapshot> {
    require(uid.isNotBlank()) { "Authenticated UID is required to observe contacts." }
    return callbackFlow {
      val registration =
        officersCollection.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
          if (error != null) {
            close(error)
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val items =
              snapshot.documents
                .mapNotNull { doc ->
                  doc.toObject(OfficerContact::class.java)?.copy(id = doc.id)
                }
                .sortedBy { it.displayName.lowercase(Locale.ROOT) }
            trySend(
              ContactsSnapshot(
                contacts = items,
                isFromCache = snapshot.metadata.isFromCache,
                hasPendingWrites = snapshot.metadata.hasPendingWrites(),
              )
            )
          }
        }
      awaitClose { registration.remove() }
    }
  }

  suspend fun addContact(uid: String, displayName: String, mobileNumber: String): Result<Unit> {
    if (uid.isBlank()) {
      return Result.failure(IllegalStateException("අනුමැතිය නොමැත."))
    }
    val cleanName = displayName.trim()
    val cleanMobile = mobileNumber.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(IllegalArgumentException("නිලය, රෙජිස්ටර් අංකය සහ නම අනිවාර්ය වේ."))
    }
    if (cleanName.length > 200) {
      return Result.failure(IllegalArgumentException("නම අක්ෂර 200 ට වඩා අඩු විය යුතුය."))
    }
    if (cleanMobile.length > 40) {
      return Result.failure(IllegalArgumentException("දුරකථන අංකය අක්ෂර 40 ට වඩා අඩු විය යුතුය."))
    }

    return try {
      val payload =
        mapOf(
          OfficerContact.FIELD_DISPLAY_NAME to cleanName,
          OfficerContact.FIELD_MOBILE_NUMBER to cleanMobile,
        )
      // Auto-generated stable Document ID for manual additions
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
      return Result.failure(IllegalStateException("අනුමැතිය නොමැත."))
    }
    if (contactId.isBlank()) {
      return Result.failure(IllegalArgumentException("වලංගු Contact ID එකක් නොමැත."))
    }
    val cleanName = displayName.trim()
    val cleanMobile = mobileNumber.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(IllegalArgumentException("නිලය, රෙජිස්ටර් අංකය සහ නම අනිවාර්ය වේ."))
    }
    if (cleanName.length > 200) {
      return Result.failure(IllegalArgumentException("නම අක්ෂර 200 ට වඩා අඩු විය යුතුය."))
    }
    if (cleanMobile.length > 40) {
      return Result.failure(IllegalArgumentException("දුරකථන අංකය අක්ෂර 40 ට වඩා අඩු විය යුතුය."))
    }

    return try {
      val payload =
        mapOf(
          OfficerContact.FIELD_DISPLAY_NAME to cleanName,
          OfficerContact.FIELD_MOBILE_NUMBER to cleanMobile,
        )
      // Update strictly in-place preserving existing Firestore Document ID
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
      return Result.failure(SecurityException("පරිපාලක අවසර අවශ්‍ය වේ."))
    }
    return try {
      val snapshot =
        firestore
          .collection(com.example.model.UserProfile.COLLECTION_USER_PROFILES)
          .get()
          .await()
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
      return CsvImportProgress(isImporting = false, errorMessage = "අනුමැතිය නොමැත.")
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return CsvImportProgress(
        isImporting = false,
        errorMessage = "අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න — CSV Import සඳහා අන්තර්ජාල සම්බන්ධතාව අනිවාර්ය වේ.",
      )
    }

    // Also pull latest server contacts if available to ensure mobile preservation is accurate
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
      return previousProgress.copy(isImporting = false, errorMessage = "අනුමැතිය නොමැත.")
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return previousProgress.copy(
        isImporting = false,
        errorMessage = "අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න.",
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
        lastError = "Import අතරතුර අන්තර්ජාල සම්බන්ධතාව විසන්ධි විය."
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
            "අනුමැතිය නොමැත — මෙම ක්‍රියාව සඳහා ඔබට අවසර නොමැත."
          FirebaseFirestoreException.Code.UNAVAILABLE ->
            "අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න."
          else -> "Cloud Firestore දෝෂයකි: ${error.localizedMessage ?: "නොදන්නා දෝෂයකි"}"
        }
      }
      else -> error.localizedMessage ?: "දත්ත සුරැකීමේදී දෝෂයක් ඇති විය."
    }
  }

  companion object {
    const val FIRESTORE_SAFE_BATCH_SIZE = 400

    /**
     * Pure planner used by production CSV import and automated unit tests:
     * - Deterministic document ID from normalized name
     * - Reuses existing manual doc ID if normalized name matches
     * - Never overwrites an existing valid mobileNumber with an empty CSV mobileNumber
     * - Splits writes into chunks strictly under Firestore's 500-op batch limit
     */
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
