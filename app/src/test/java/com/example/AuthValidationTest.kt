package com.example

import com.example.data.AuthValidation
import com.example.model.AuthProviderType
import com.example.model.AuthState
import com.example.model.UserProfile
import com.example.model.UserRole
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
  fun `rejects invalid registration inputs cleanly`() {
    assertNotNull(AuthValidation.validateFullName("   "))
    assertNotNull(AuthValidation.validateFullName("A"))
    assertNotNull(AuthValidation.validateEmail("not-an-email"))
    assertNotNull(AuthValidation.validateMobileNumber("", required = true))
    assertNotNull(AuthValidation.validateMobileNumber("071abc1234", required = true))
    assertNotNull(AuthValidation.validateMobileNumber("12345", required = true))
    assertNotNull(AuthValidation.validatePassword("12345"))
    assertNotNull(AuthValidation.validateConfirmPassword("Secret123", "Different"))
  }

  @Test
  fun `user profile firestore map contains strictly displayName and mobileNumber`() {
    val profile =
      UserProfile(
        uid = "uid_test_1",
        displayName = "  SI Perera  ",
        mobileNumber = " 0710000001 ",
      )
    val map = profile.toFirestoreMap()
    assertEquals(setOf("displayName", "mobileNumber"), map.keys)
    assertEquals("SI Perera", map["displayName"])
    assertEquals("0710000001", map["mobileNumber"])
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
    assertTrue(adminUser.isAdmin)
  }
}
