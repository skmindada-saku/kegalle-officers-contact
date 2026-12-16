package com.example.model

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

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
) {
  fun toFirestoreMap(): Map<String, Any> {
    return mapOf(
      FIELD_DISPLAY_NAME to displayName.trim(),
      FIELD_MOBILE_NUMBER to mobileNumber.trim(),
    )
  }

  companion object {
    const val COLLECTION_USER_PROFILES = "userProfiles"
    const val COLLECTION_ADMIN_USERS = "adminUsers"
    const val FIELD_DISPLAY_NAME = "displayName"
    const val FIELD_MOBILE_NUMBER = "mobileNumber"
    const val FIELD_ROLE = "role"
    const val FIELD_ACTIVE = "active"
    const val ROLE_ADMIN_VALUE = "admin"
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
    val needsMobilePrompt: Boolean = false,
  ) : AuthState {
    val isAdmin: Boolean
      get() = role == UserRole.ADMIN
  }
}
