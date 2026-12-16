package com.example.data

import com.example.model.PublicDirectoryUser
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale

class PublicDirectoryRepository(
  private val firestore: FirebaseFirestore,
) {
  private val publicDirectoryCollection =
    firestore.collection(UserProfile.COLLECTION_PUBLIC_USER_DIRECTORY)

  /**
   * Streams only consented users from publicUserDirectory/{randomDocId}.
   * Contains strictly displayName, mobileNumber, createdAt, and updatedAt — never UIDs or emails.
   */
  fun observePublicUsers(uid: String): Flow<List<PublicDirectoryUser>> {
    require(uid.isNotBlank()) { "Authenticated UID is required to observe public user directory." }
    return callbackFlow {
      val registration =
        publicDirectoryCollection.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
          if (error != null) {
            close(error)
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val users =
              snapshot.documents
                .mapNotNull { doc ->
                  doc.toObject(PublicDirectoryUser::class.java)?.copy(id = doc.id)
                }
                .filter { it.displayName.isNotBlank() && it.mobileNumber.isNotBlank() }
                .sortedBy { it.displayName.lowercase(Locale.ROOT) }
            trySend(users)
          }
        }
      awaitClose { registration.remove() }
    }
  }
}
