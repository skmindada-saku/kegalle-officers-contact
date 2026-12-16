package com.example.csv

import androidx.annotation.StringRes

data class ParsedCsvRow(
  val rowNumber: Int,
  val displayName: String,
  val mobileNumber: String,
  val isValid: Boolean,
  val isDuplicateInFile: Boolean = false,
  val errorReason: String? = null,
)

data class CsvPreviewSummary(
  val totalRows: Int,
  val validRecords: List<ParsedCsvRow>,
  val missingMobileCount: Int,
  val missingNameCount: Int,
  val duplicateNameCount: Int,
  val invalidRecordsCount: Int,
  val ignoredExtraColumns: List<String>,
  val allRows: List<ParsedCsvRow>,
)

sealed interface CsvParseResult {
  data class Success(val summary: CsvPreviewSummary) : CsvParseResult

  data class Error(
    val message: String,
    @StringRes val messageResId: Int? = null,
    val formatArgs: List<String> = emptyList(),
  ) : CsvParseResult
}

data class CsvBatchPayload(
  val docId: String,
  val displayName: String,
  val mobileNumber: String,
)

data class CsvImportProgress(
  val isImporting: Boolean = false,
  val totalToImport: Int = 0,
  val processedCount: Int = 0,
  val importedCount: Int = 0,
  val preservedMobileCount: Int = 0,
  val completedBatches: Int = 0,
  val totalBatches: Int = 0,
  val failedBatches: List<List<CsvBatchPayload>> = emptyList(),
  val errorMessage: String? = null,
  val isCompleted: Boolean = false,
)
