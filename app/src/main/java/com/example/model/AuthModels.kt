package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Locale

enum class UserRole {
  USER,
  ADMIN,
}

enum class AuthProviderType {
  GOOGLE,
  EMAIL,
  PHONE,
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val uid: String = "",
  val displayName: String = "",
  val mobileNumber: String = "",
  val directoryConsent: Boolean = false,
) {
  fun toFirestoreMap(includeConsent: Boolean = false): Map<String, Any> {
    val cleanName = displayName.trim()
    val cleanMobile = mobileNumber.trim()
    return if (includeConsent) {
      mapOf(
        FIELD_DISPLAY_NAME to cleanName,
        FIELD_MOBILE_NUMBER to cleanMobile,
        FIELD_DIRECTORY_CONSENT to directoryConsent,
      )
    } else {
      mapOf(
        FIELD_DISPLAY_NAME to cleanName,
        FIELD_MOBILE_NUMBER to cleanMobile,
      )
    }
  }

  companion object {
    const val COLLECTION_USER_PROFILES = "userProfiles"
    const val COLLECTION_ADMIN_USERS = "adminUsers"
    const val COLLECTION_PUBLIC_USER_DIRECTORY = "publicUserDirectory"
    const val COLLECTION_USER_DIRECTORY_OWNERS = "userDirectoryOwners"

    const val FIELD_DISPLAY_NAME = "displayName"
    const val FIELD_MOBILE_NUMBER = "mobileNumber"
    const val FIELD_DIRECTORY_CONSENT = "directoryConsent"
    const val FIELD_PUBLIC_DOC_ID = "publicDocId"
    const val FIELD_CREATED_AT = "createdAt"
    const val FIELD_UPDATED_AT = "updatedAt"
    const val FIELD_ROLE = "role"
    const val FIELD_ACTIVE = "active"
    const val ROLE_ADMIN_VALUE = "admin"
  }
}

@Keep
@IgnoreExtraProperties
data class PublicDirectoryUser(
  @DocumentId val id: String = "",
  val displayName: String = "",
  val mobileNumber: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun matchesQuery(rawQuery: String): Boolean {
    val query = rawQuery.trim()
    if (query.isEmpty()) return true
    val lowerQuery = query.lowercase(Locale.ROOT)
    val digitsOnlyQuery = query.filter { it.isDigit() }
    val nameMatch = displayName.lowercase(Locale.ROOT).contains(lowerQuery)
    val mobileMatch =
      mobileNumber.lowercase(Locale.ROOT).contains(lowerQuery) ||
        (digitsOnlyQuery.length >= 2 && mobileNumber.filter { it.isDigit() }.contains(digitsOnlyQuery))
    return nameMatch || mobileMatch
  }
}

data class CsvImportAuditSummary(
  val timestampMillis: Long,
  val totalRows: Int,
  val importedCount: Int,
  val preservedMobileCount: Int,
)

sealed interface AuthState {
  data class SetupRequired(
    val missingKeys: List<String>,
    val detail: String? = null,
  ) : AuthState

  data object CheckingSession : AuthState

  data class Unauthenticated(
    val message: String? = null,
    val isError: Boolean = false,
  ) : AuthState

  data class EmailVerificationPending(
    val uid: String,
    val email: String,
    val displayName: String,
    val statusMessage: String? = null,
    val isError: Boolean = false,
  ) : AuthState

  data class Authenticated(
    val uid: String,
    val email: String,
    val displayName: String,
    val mobileNumber: String,
    val role: UserRole,
    val providerType: AuthProviderType,
    val directoryConsent: Boolean = false,
    val needsMobilePrompt: Boolean = false,
    val isProfileOfflineCached: Boolean = false,
  ) : AuthState {
    val isAdmin: Boolean
      get() = role == UserRole.ADMIN
  }
}
