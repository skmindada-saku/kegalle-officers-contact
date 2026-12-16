package com.example.model

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.security.MessageDigest
import java.util.Locale

/**
 * Strictly holds ONLY two persisted Firestore fields:
 * - displayName: "Rank Reg.No Name"
 * - mobileNumber: "Mobile Number"
 *
 * No extra metadata, NIC, branch, duty detail, or status fields are permitted.
 */
@Keep
@IgnoreExtraProperties
data class OfficerContact(
  @DocumentId val id: String = "",
  val displayName: String = "",
  val mobileNumber: String = "",
) {
  fun toFirestoreMap(): Map<String, Any> {
    return mapOf(
      FIELD_DISPLAY_NAME to displayName.trim(),
      FIELD_MOBILE_NUMBER to mobileNumber.trim(),
    )
  }

  fun matchesQuery(query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true
    val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val normalizedName = displayName.lowercase(Locale.ROOT)
    val normalizedNumber = mobileNumber.lowercase(Locale.ROOT)
    val digitsOnlyNumber = mobileNumber.filter { it.isDigit() }

    return tokens.all { token ->
      val lowerToken = token.lowercase(Locale.ROOT)
      val digitsToken = token.filter { it.isDigit() }
      normalizedName.contains(lowerToken) ||
        normalizedNumber.contains(lowerToken) ||
        (digitsToken.isNotEmpty() && digitsOnlyNumber.contains(digitsToken))
    }
  }

  companion object {
    const val COLLECTION_OFFICERS = "officers"
    const val COLLECTION_USER_ACCESS = "userAccess"
    const val FIELD_DISPLAY_NAME = "displayName"
    const val FIELD_MOBILE_NUMBER = "mobileNumber"
    const val FIELD_ACTIVE = "active"

    fun normalizeNameKey(displayName: String): String {
      return displayName.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
    }

    /**
     * Generates a deterministic Firestore-safe document ID from the normalized contact name.
     * Supports both Sinhala and English characters and always matches ^[a-zA-Z0-9_\-]+$.
     */
    fun deterministicImportId(displayName: String): String {
      val normalized = normalizeNameKey(displayName)
      val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
      val hex = digest.joinToString("") { "%02x".format(it) }
      return "imp_${hex.take(28)}"
    }
  }
}
