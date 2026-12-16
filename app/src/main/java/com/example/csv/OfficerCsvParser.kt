package com.example.csv

import com.example.model.OfficerContact
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * RFC-4180 compliant CSV parser for Kegalle Police contacts.
 * - Supports UTF-8 and UTF-8 BOM
 * - Supports Sinhala Unicode characters
 * - Handles commas and newlines inside quoted fields and escaped quotes ("")
 * - Handles CRLF and LF line endings
 * - Selects ONLY "Rank Reg.No Name" and "Mobile Number" by header name
 * - Strictly ignores all other columns (ID, NIC Number, Branch, Duty Detail, Status, etc.)
 * - Preserves mobileNumber as exact String (keeps leading zeros and +94 prefix)
 */
object OfficerCsvParser {
  private const val HEADER_NAME = "Rank Reg.No Name"
  private const val HEADER_MOBILE = "Mobile Number"

  fun parse(inputStream: InputStream): CsvParseResult {
    val text =
      InputStreamReader(inputStream, StandardCharsets.UTF_8).use { reader ->
        reader.readText()
      }
    return parseString(text)
  }

  fun parseString(rawContent: String): CsvParseResult {
    if (rawContent.isBlank()) {
      return CsvParseResult.Error("CSV ගොනුව හිස්ය. වලංගු CSV ගොනුවක් තෝරන්න.")
    }

    val content = rawContent.removePrefix("\uFEFF")
    val rows = parseCsvRecords(content)
    if (rows.isEmpty()) {
      return CsvParseResult.Error("CSV ගොනුවේ දත්ත හමු නොවීය.")
    }

    val headers = rows.first().map { it.trim() }
    val nameColIdx = headers.indexOfFirst { normalizeHeader(it) == normalizeHeader(HEADER_NAME) }
    val mobileColIdx = headers.indexOfFirst { normalizeHeader(it) == normalizeHeader(HEADER_MOBILE) }

    if (nameColIdx == -1 || mobileColIdx == -1) {
      val missingCols = buildList {
        if (nameColIdx == -1) add(HEADER_NAME)
        if (mobileColIdx == -1) add(HEADER_MOBILE)
      }
      return CsvParseResult.Error(
        "අවශ්‍ය CSV තීරු (Columns) හමු නොවීය: ${missingCols.joinToString(", ")}. " +
          "නිවැරදි Header නාම: \"$HEADER_NAME, $HEADER_MOBILE\""
      )
    }

    val ignoredColumns =
      headers.filterIndexed { index, header ->
        index != nameColIdx && index != mobileColIdx && header.isNotBlank()
      }

    val dataRows = rows.drop(1)
    if (dataRows.isEmpty()) {
      return CsvParseResult.Error("CSV Header එක පමණක් ඇත. සම්බන්ධතා දත්ත නොමැත.")
    }

    val seenKeys = mutableMapOf<String, Int>()
    val allParsed = mutableListOf<ParsedCsvRow>()
    val deduplicatedValid = linkedMapOf<String, ParsedCsvRow>()

    var missingMobileCount = 0
    var missingNameCount = 0
    var duplicateNameCount = 0
    var invalidCount = 0

    dataRows.forEachIndexed { idx, cells ->
      val rowNumber = idx + 2
      // Skip completely empty trailing lines
      if (cells.all { it.isBlank() }) {
        return@forEachIndexed
      }

      val rawName = cells.getOrNull(nameColIdx)?.trim().orEmpty()
      val rawMobile = cells.getOrNull(mobileColIdx)?.trim().orEmpty()

      if (rawName.isEmpty()) {
        missingNameCount++
        invalidCount++
        allParsed.add(
          ParsedCsvRow(
            rowNumber = rowNumber,
            displayName = "",
            mobileNumber = rawMobile,
            isValid = false,
            errorReason = "නිලය, අංකය සහ නම හිස්ය",
          )
        )
        return@forEachIndexed
      }

      if (rawMobile.isEmpty()) {
        missingMobileCount++
      }

      val normalizedKey = OfficerContact.normalizeNameKey(rawName)
      val isDup = seenKeys.containsKey(normalizedKey)
      if (isDup) {
        duplicateNameCount++
        val existing = deduplicatedValid[normalizedKey]
        // Keep non-empty mobile if an earlier duplicate had empty mobile
        if (existing != null && existing.mobileNumber.isEmpty() && rawMobile.isNotEmpty()) {
          deduplicatedValid[normalizedKey] = existing.copy(mobileNumber = rawMobile)
        }
        allParsed.add(
          ParsedCsvRow(
            rowNumber = rowNumber,
            displayName = rawName,
            mobileNumber = rawMobile,
            isValid = true,
            isDuplicateInFile = true,
            errorReason = "එකම නම නැවත පවතී (Duplicate)",
          )
        )
      } else {
        seenKeys[normalizedKey] = rowNumber
        val row =
          ParsedCsvRow(
            rowNumber = rowNumber,
            displayName = rawName,
            mobileNumber = rawMobile,
            isValid = true,
            isDuplicateInFile = false,
          )
        deduplicatedValid[normalizedKey] = row
        allParsed.add(row)
      }
    }

    if (allParsed.isEmpty()) {
      return CsvParseResult.Error("CSV ගොනුවේ වලංගු පේළි හමු නොවීය.")
    }

    return CsvParseResult.Success(
      CsvPreviewSummary(
        totalRows = allParsed.size,
        validRecords = deduplicatedValid.values.toList(),
        missingMobileCount = missingMobileCount,
        missingNameCount = missingNameCount,
        duplicateNameCount = duplicateNameCount,
        invalidRecordsCount = invalidCount,
        ignoredExtraColumns = ignoredColumns,
        allRows = allParsed,
      )
    )
  }

  private fun normalizeHeader(header: String): String {
    return header.trim().replace(Regex("\\s+"), " ").lowercase()
  }

  internal fun parseCsvRecords(input: String): List<List<String>> {
    val records = mutableListOf<List<String>>()
    var currentRow = mutableListOf<String>()
    val currentField = StringBuilder()
    var inQuotes = false
    var i = 0

    while (i < input.length) {
      val c = input[i]
      if (inQuotes) {
        if (c == '"') {
          if (i + 1 < input.length && input[i + 1] == '"') {
            currentField.append('"')
            i += 2
            continue
          } else {
            inQuotes = false
          }
        } else {
          currentField.append(c)
        }
      } else {
        when (c) {
          '"' -> {
            if (currentField.isEmpty()) {
              inQuotes = true
            } else {
              currentField.append(c)
            }
          }
          ',' -> {
            currentRow.add(currentField.toString())
            currentField.setLength(0)
          }
          '\r' -> {
            if (i + 1 < input.length && input[i + 1] == '\n') {
              i++
            }
            currentRow.add(currentField.toString())
            currentField.setLength(0)
            records.add(currentRow)
            currentRow = mutableListOf()
          }
          '\n' -> {
            currentRow.add(currentField.toString())
            currentField.setLength(0)
            records.add(currentRow)
            currentRow = mutableListOf()
          }
          else -> currentField.append(c)
        }
      }
      i++
    }

    if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
      currentRow.add(currentField.toString())
      records.add(currentRow)
    }

    return records
  }
}
