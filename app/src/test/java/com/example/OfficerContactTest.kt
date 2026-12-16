package com.example

import com.example.model.OfficerContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficerContactTest {

  private val sampleContacts =
    listOf(
      OfficerContact(id = "c1", displayName = "IP 10234 කේ.පී. සමන් පෙරේරා", mobileNumber = "0712345678"),
      OfficerContact(id = "c2", displayName = "SI 20456 A.B. Jayawardena", mobileNumber = "+94771234567"),
      OfficerContact(id = "c3", displayName = "PC 45890 නිමල් බණ්ඩාර", mobileNumber = ""),
    )

  @Test
  fun `search by rank matches correctly`() {
    val results = sampleContacts.filter { it.matchesQuery("SI") }
    assertEquals(1, results.size)
    assertEquals("c2", results.first().id)
  }

  @Test
  fun `search by registration number matches correctly`() {
    val results = sampleContacts.filter { it.matchesQuery("45890") }
    assertEquals(1, results.size)
    assertEquals("c3", results.first().id)
  }

  @Test
  fun `search by Sinhala name matches correctly`() {
    val results = sampleContacts.filter { it.matchesQuery("සමන්") }
    assertEquals(1, results.size)
    assertEquals("c1", results.first().id)
  }

  @Test
  fun `search by mobile number preserves leading zero`() {
    val results = sampleContacts.filter { it.matchesQuery("071234") }
    assertEquals(1, results.size)
    assertEquals("0712345678", results.first().mobileNumber)
  }

  @Test
  fun `empty mobile number is permitted and preserved`() {
    assertEquals("", sampleContacts[2].mobileNumber)
    assertTrue(sampleContacts[2].matchesQuery("නිමල්"))
  }

  @Test
  fun `toFirestoreMap contains strictly two fields and no id or extra metadata`() {
    val map = sampleContacts[0].toFirestoreMap()
    assertEquals(setOf("displayName", "mobileNumber"), map.keys)
    assertEquals("IP 10234 කේ.පී. සමන් පෙරේරා", map["displayName"])
    assertEquals("0712345678", map["mobileNumber"])
    assertFalse(map.containsKey("id"))
    assertFalse(map.containsKey("branch"))
    assertFalse(map.containsKey("nic"))
  }

  @Test
  fun `deterministicImportId is stable across whitespace differences and supports Sinhala`() {
    val id1 = OfficerContact.deterministicImportId("  PC 12345   කසුන්  ")
    val id2 = OfficerContact.deterministicImportId("pc 12345 කසුන්")
    val id3 = OfficerContact.deterministicImportId("SI 99999 කසුන්")
    assertEquals(id1, id2)
    assertNotEquals(id1, id3)
    assertTrue(id1.matches(Regex("^[a-zA-Z0-9_\\-]+$")))
  }
}
