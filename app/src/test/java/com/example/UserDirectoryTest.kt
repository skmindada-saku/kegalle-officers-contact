package com.example

import com.example.model.PublicDirectoryUser
import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserDirectoryTest {

  @Test
  fun `public directory model exposes only displayName and mobileNumber fields without UID or email`() {
    val declaredFieldNames =
      PublicDirectoryUser::class.java.declaredFields.map { it.name }.toSet()

    assertFalse(declaredFieldNames.contains("uid"))
    assertFalse(declaredFieldNames.contains("email"))
    assertFalse(declaredFieldNames.contains("password"))
    assertTrue(declaredFieldNames.contains("displayName"))
    assertTrue(declaredFieldNames.contains("mobileNumber"))

    val defaultProfile = UserProfile(uid = "secret_uid", displayName = "PC Test", mobileNumber = "0711112222")
    assertFalse("New profiles must have directoryConsent = false by default", defaultProfile.directoryConsent)
  }

  @Test
  fun `public directory search matches name and mobile number formatting variants`() {
    val user =
      PublicDirectoryUser(
        id = "rand_doc_id_1",
        displayName = "PC 45120 K.P. Saman Kumara",
        mobileNumber = "+94 71 234 5678",
      )

    assertTrue(user.matchesQuery(""))
    assertTrue(user.matchesQuery("saman"))
    assertTrue(user.matchesQuery("45120"))
    assertTrue(user.matchesQuery("071 234".replaceFirst("0", "")))
    assertTrue(user.matchesQuery("712345678"))
    assertFalse(user.matchesQuery("0779999999"))
    assertFalse(user.matchesQuery("unmatched officer"))
  }
}
