package com.example.data

import com.example.model.AuthProviderType
import com.google.firebase.auth.GoogleAuthProvider

enum class VerificationGateDecision {
  ALLOW_ACCESS,
  REQUIRE_EMAIL_VERIFICATION,
}

/**
 * Pure session-verification policy helpers shared by AuthRepository and unit tests:
 * - Google Sign-In sessions NEVER enter the email verification loop.
 * - Verified Email/Password accounts proceed directly to the directory without re-prompting.
 * - Unverified Email/Password accounts pause at EmailVerificationPending.
 */
object AuthSessionPolicy {
  fun detectProviderType(providerIds: Collection<String>, phoneNumber: String?): AuthProviderType {
    return when {
      providerIds.any { it == GoogleAuthProvider.PROVIDER_ID } -> AuthProviderType.GOOGLE
      providerIds.any { it == "phone" } || !phoneNumber.isNullOrBlank() -> AuthProviderType.PHONE
      else -> AuthProviderType.EMAIL
    }
  }

  fun isVerifiedSession(
    providerIds: Collection<String>,
    isEmailVerified: Boolean,
    phoneNumber: String?,
  ): Boolean {
    if (providerIds.any { it == GoogleAuthProvider.PROVIDER_ID }) return true
    if (providerIds.any { it == "phone" } || !phoneNumber.isNullOrBlank()) return true
    return isEmailVerified
  }

  fun evaluateSignInGate(
    signedInViaGoogle: Boolean,
    providerIds: Collection<String>,
    isEmailVerified: Boolean,
    phoneNumber: String?,
  ): VerificationGateDecision {
    if (signedInViaGoogle) return VerificationGateDecision.ALLOW_ACCESS
    return if (isVerifiedSession(providerIds, isEmailVerified, phoneNumber)) {
      VerificationGateDecision.ALLOW_ACCESS
    } else {
      VerificationGateDecision.REQUIRE_EMAIL_VERIFICATION
    }
  }
}
