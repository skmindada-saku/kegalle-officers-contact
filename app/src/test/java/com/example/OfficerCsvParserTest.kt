package com.example

import com.example.csv.CsvParseResult
import com.example.csv.OfficerCsvParser
import com.example.data.ContactsRepository
import com.example.model.OfficerContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficerCsvParserTest {

  @Test
  fun `parses UTF-8 BOM, Sinhala, CRLF, quoted commas, and ignores extra columns`() {
    val csv =
      "\uFEFFID,Rank Reg.No Name,NIC Number,Branch,Mobile Number,Duty Detail,Status\r\n" +
        "1,\"PC 1001 \"\"සමන්\"\", පෙරේරා\",900000000V,Kegalle,0710000001,Patrol,Active\r\n" +
        "2,SI 2002 N. Silva,910000000V,Crime,+94770000002,Desk,Active\r\n" +
        "3,WPC 3003 කුමාරි,920000000V,HQ,,Office,Leave\r\n"

    val result = OfficerCsvParser.parseString(csv)
    assertTrue(result is CsvParseResult.Success)
    val summary = (result as CsvParseResult.Success).summary

    assertEquals(3, summary.totalRows)
    assertEquals(3, summary.validRecords.size)
    assertEquals(1, summary.missingMobileCount)
    assertEquals(0, summary.missingNameCount)
    assertEquals(0, summary.duplicateNameCount)
    assertEquals(0, summary.invalidRecordsCount)
    assertEquals(
      listOf("ID", "NIC Number", "Branch", "Duty Detail", "Status"),
      summary.ignoredExtraColumns,
    )
    assertEquals("PC 1001 \"සමන්\", පෙරේරා", summary.validRecords[0].displayName)
    assertEquals("0710000001", summary.validRecords[0].mobileNumber)
    assertEquals("+94770000002", summary.validRecords[1].mobileNumber)
    assertEquals("", summary.validRecords[2].mobileNumber)
  }

  @Test
  fun `missing required headers returns clear error`() {
    val csv = "Name,Phone\nPC 1001 Test,0710000001\n"
    val result = OfficerCsvParser.parseString(csv)
    assertTrue(result is CsvParseResult.Error)
  }

  @Test
  fun `empty displayName is counted as invalid and missing name`() {
    val csv =
      "Rank Reg.No Name,Mobile Number\n" +
        ",0710000001\n" +
        "PC 1002 Valid,0710000002\n"

    val result = OfficerCsvParser.parseString(csv) as CsvParseResult.Success
    assertEquals(2, result.summary.totalRows)
    assertEquals(1, result.summary.validRecords.size)
    assertEquals(1, result.summary.missingNameCount)
    assertEquals(1, result.summary.invalidRecordsCount)
  }

  @Test
  fun `duplicate names in CSV are counted and deduplicated`() {
    val csv =
      "Rank Reg.No Name,Mobile Number\n" +
        "PC 1001 Perera,\n" +
        "PC 1001 Perera,0710000099\n"

    val result = OfficerCsvParser.parseString(csv) as CsvParseResult.Success
    assertEquals(2, result.summary.totalRows)
    assertEquals(1, result.summary.validRecords.size)
    assertEquals(1, result.summary.duplicateNameCount)
    assertEquals("0710000099", result.summary.validRecords.first().mobileNumber)
  }

  @Test
  fun `reimport preserves existing valid mobileNumber when CSV mobile is empty and reuses deterministic ID`() {
    val csv =
      "Rank Reg.No Name,Mobile Number\n" +
        "IP 1001 Nimal,\n" +
        "SI 2002 Kamal,0770000022\n"
    val summary = (OfficerCsvParser.parseString(csv) as CsvParseResult.Success).summary

    val existing =
      listOf(
        OfficerContact(
          id = OfficerContact.deterministicImportId("IP 1001 Nimal"),
          displayName = "IP 1001 Nimal",
          mobileNumber = "0710000011",
        )
      )

    val plan = ContactsRepository.prepareImportPlan(summary.validRecords, existing)
    assertEquals(1, plan.preservedMobileCount)
    val payloads = plan.batches.flatten()
    assertEquals(2, payloads.size)
    assertEquals(existing[0].id, payloads[0].docId)
    assertEquals("0710000011", payloads[0].mobileNumber)
    assertEquals("0770000022", payloads[1].mobileNumber)
  }

  @Test
  fun `large CSV exceeding 500 records is split into batches strictly under 500`() {
    val sb = StringBuilder("Rank Reg.No Name,Mobile Number\n")
    for (i in 1..1050) {
      sb.append("PC $i Officer $i,071000${i.toString().padStart(4, '0')}\n")
    }
    val summary = (OfficerCsvParser.parseString(sb.toString()) as CsvParseResult.Success).summary
    assertEquals(1050, summary.validRecords.size)

    val plan = ContactsRepository.prepareImportPlan(summary.validRecords, emptyList())
    assertEquals(3, plan.batches.size)
    assertTrue(plan.batches.all { it.size < 500 })
    assertEquals(400, plan.batches[0].size)
    assertEquals(400, plan.batches[1].size)
    assertEquals(250, plan.batches[2].size)
  }
}
