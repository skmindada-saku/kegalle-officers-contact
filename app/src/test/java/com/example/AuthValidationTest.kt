package com.example

import com.example.data.AuthSessionPolicy
import com.example.data.AuthValidation
import com.example.data.VerificationGateDecision
import com.example.model.AuthProviderType
import com.example.model.AuthState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.auth.GoogleAuthProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {

  @Test
  fun `validates full name, email, mobile number, and matching passwords`() {
    assertNull(AuthValidation.validateFullName("PC 12345 Saman Kumara"))
    assertNull(AuthValidation.validateEmail("officer@kegalle.police.lk"))
    assertNull(AuthValidation.validateMobileNumber("0712345678", required = true))
    assertNull(AuthValidation.validateMobileNumber("+94 77 123 4567", required = true))
    assertNull(AuthValidation.validatePassword("Secret123"))
    assertNull(AuthValidation.validateConfirmPassword("Secret123", "Secret123"))
  }

  @Test
  fun `rejects invalid registration inputs cleanly with localized error metadata`() {
    assertNotNull(AuthValidation.validateFullName("   "))
    assertNotNull(AuthValidation.validateFullName("A"))
    assertNotNull(AuthValidation.validateEmail("not-an-email"))
    assertNotNull(AuthValidation.validateMobileNumber("", required = true))
    assertNotNull(AuthValidation.validateMobileNumber("071abc1234", required = true))
    assertNotNull(AuthValidation.validateMobileNumber("12345", required = true))
    assertNotNull(AuthValidation.validatePassword("12345"))
    assertNotNull(AuthValidation.validateConfirmPassword("Secret123", "Different"))

    assertEquals(R.string.error_name_empty, AuthValidation.validateFullNameError("")?.resId)
    assertEquals(R.string.error_email_invalid, AuthValidation.validateEmailError("bad")?.resId)
    assertEquals(
      R.string.error_mobile_empty,
      AuthValidation.validateMobileNumberError("", required = true)?.resId,
    )
    assertEquals(
      R.string.error_password_mismatch,
      AuthValidation.validateConfirmPasswordError("Abc123", "Xyz123")?.resId,
    )
  }

  @Test
  fun `user profile firestore map defaults directoryConsent off and exposes clean fields`() {
    val profile =
      UserProfile(
        uid = "uid_test_1",
        displayName = "  SI Perera  ",
        mobileNumber = " 0710000001 ",
      )
    assertFalse(profile.directoryConsent)

    val basicMap = profile.toFirestoreMap()
    assertEquals(setOf("displayName", "mobileNumber"), basicMap.keys)
    assertEquals("SI Perera", basicMap["displayName"])
    assertEquals("0710000001", basicMap["mobileNumber"])

    val consentMap = profile.copy(directoryConsent = true).toFirestoreMap(includeConsent = true)
    assertEquals(setOf("displayName", "mobileNumber", "directoryConsent"), consentMap.keys)
    assertEquals(true, consentMap["directoryConsent"])
  }

  @Test
  fun `authenticated state reflects USER vs ADMIN privilege accurately`() {
    val normalUser =
      AuthState.Authenticated(
        uid = "u1",
        email = "u1@example.com",
        displayName = "User One",
        mobileNumber = "0710000001",
        role = UserRole.USER,
        providerType = AuthProviderType.GOOGLE,
      )
    val adminUser = normalUser.copy(role = UserRole.ADMIN)

    assertFalse(normalUser.isAdmin)
    assertFalse(normalUser.directoryConsent)
    assertTrue(adminUser.isAdmin)
  }

  @Test
  fun `google sign-in never enters email verification pending state`() {
    assertEquals(
      VerificationGateDecision.ALLOW_ACCESS,
      AuthSessionPolicy.evaluateSignInGate(
        signedInViaGoogle = true,
        providerIds = listOf("password"),
        isEmailVerified = false,
        phoneNumber = null,
      ),
    )
    assertEquals(
      VerificationGateDecision.ALLOW_ACCESS,
      AuthSessionPolicy.evaluateSignInGate(
        signedInViaGoogle = false,
        providerIds = listOf(GoogleAuthProvider.PROVIDER_ID),
        isEmailVerified = false,
        phoneNumber = null,
      ),
    )
    assertTrue(
      AuthSessionPolicy.isVerifiedSession(
        providerIds = listOf(GoogleAuthProvider.PROVIDER_ID),
        isEmailVerified = false,
        phoneNumber = null,
      )
    )
    assertEquals(
      AuthProviderType.GOOGLE,
      AuthSessionPolicy.detectProviderType(listOf("password", GoogleAuthProvider.PROVIDER_ID), null),
    )
  }

  @Test
  fun `verified email account proceeds without repeated verification loop while unverified waits`() {
    assertEquals(
      VerificationGateDecision.ALLOW_ACCESS,
      AuthSessionPolicy.evaluateSignInGate(
        signedInViaGoogle = false,
        providerIds = listOf("password"),
        isEmailVerified = true,
        phoneNumber = null,
      ),
    )
    assertEquals(
      VerificationGateDecision.REQUIRE_EMAIL_VERIFICATION,
      AuthSessionPolicy.evaluateSignInGate(
        signedInViaGoogle = false,
        providerIds = listOf("password"),
        isEmailVerified = false,
        phoneNumber = null,
      ),
    )
  }
}
