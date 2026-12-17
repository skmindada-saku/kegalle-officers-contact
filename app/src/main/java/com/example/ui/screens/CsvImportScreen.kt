package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.csv.CsvImportProgress
import com.example.csv.CsvParseResult
import com.example.csv.CsvPreviewSummary
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportScreen(
  isOnline: Boolean,
  isParsing: Boolean,
  parseResult: CsvParseResult?,
  importProgress: CsvImportProgress,
  onSelectCsvUri: (android.net.Uri) -> Unit,
  onConfirmImport: (CsvPreviewSummary) -> Unit,
  onRetryFailedBatches: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(enabled = !importProgress.isImporting) { onBack() }

  val filePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onSelectCsvUri(uri)
      }
    }

  val neo = LocalNeoColors.current
  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = neo.bgMid,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.title_csv_import)) },
        navigationIcon = {
          IconButton(
            onClick = { if (!importProgress.isImporting) onBack() },
            enabled = !importProgress.isImporting,
            modifier = Modifier.size(48.dp).testTag("csv_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.action_back),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = neo.headerGradientStart,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (!isOnline) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(StatusErrorBg, MaterialTheme.shapes.medium)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.WifiOff,
              contentDescription = null,
              tint = StatusError,
            )
            Text(
              text = stringResource(R.string.csv_requires_internet),
              style = MaterialTheme.typography.bodyMedium,
              color = StatusError,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.csv_format_title),
              style = MaterialTheme.typography.titleMedium,
              color = neo.textPrimary,
            )
            Text(
              text = stringResource(R.string.csv_format_rules),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
              onClick = {
                filePickerLauncher.launch(
                  arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/csv")
                )
              },
              enabled = !importProgress.isImporting && !isParsing,
              colors = ButtonDefaults.buttonColors(containerColor = neo.accentPrimary),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("csv_select_file_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.UploadFile,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(stringResource(R.string.csv_select_file))
            }
          }
        }

        if (isParsing) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(stringResource(R.string.csv_parsing), style = MaterialTheme.typography.titleMedium)
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
          }
        }

        when (parseResult) {
          is CsvParseResult.Error -> {
            val localizedError =
              parseResult.messageResId?.let { resId ->
                if (parseResult.formatArgs.isEmpty()) stringResource(resId)
                else stringResource(resId, *parseResult.formatArgs.toTypedArray())
              } ?: parseResult.message
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = StatusErrorBg),
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(imageVector = Icons.Filled.Error, contentDescription = null, tint = StatusError)
                Text(
                  text = localizedError,
                  style = MaterialTheme.typography.bodyMedium,
                  color = StatusError,
                )
              }
            }
          }
          is CsvParseResult.Success -> {
            val summary = parseResult.summary
            CsvPreviewCard(
              summary = summary,
              isOnline = isOnline,
              importProgress = importProgress,
              onConfirmImport = { onConfirmImport(summary) },
              onRetryFailedBatches = onRetryFailedBatches,
            )
          }
          null -> Unit
        }

        if (importProgress.isImporting || importProgress.isCompleted || importProgress.errorMessage != null) {
          CsvImportProgressCard(
            progress = importProgress,
            onRetryFailed = onRetryFailedBatches,
          )
        }
      }
    }
  }
}

@Composable
private fun CsvPreviewCard(
  summary: CsvPreviewSummary,
  isOnline: Boolean,
  importProgress: CsvImportProgress,
  onConfirmImport: () -> Unit,
  onRetryFailedBatches: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("csv_preview_card"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val neo = LocalNeoColors.current
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(imageVector = Icons.Filled.Description, contentDescription = null, tint = neo.accentPrimary)
        Text(
          text = stringResource(R.string.csv_preview_title),
          style = MaterialTheme.typography.titleMedium,
          color = neo.textPrimary,
        )
      }

      HorizontalDivider()

      PreviewMetricRow(stringResource(R.string.csv_metric_total), summary.totalRows.toString())
      PreviewMetricRow(stringResource(R.string.csv_metric_valid), summary.validRecords.size.toString())
      PreviewMetricRow(stringResource(R.string.csv_metric_missing_mobile), summary.missingMobileCount.toString())
      PreviewMetricRow(stringResource(R.string.csv_metric_missing_name), summary.missingNameCount.toString())
      PreviewMetricRow(stringResource(R.string.csv_metric_duplicates), summary.duplicateNameCount.toString())
      PreviewMetricRow(stringResource(R.string.csv_metric_invalid), summary.invalidRecordsCount.toString())

      if (summary.ignoredExtraColumns.isNotEmpty()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(StatusInfoBg, MaterialTheme.shapes.small)
              .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(imageVector = Icons.Filled.Warning, contentDescription = null, tint = neo.accentPrimary)
          Text(
            text =
              stringResource(
                R.string.csv_ignored_columns,
                summary.ignoredExtraColumns.joinToString(", "),
              ),
            style = MaterialTheme.typography.bodyMedium,
            color = neo.textPrimary,
          )
        }
      }

      if (summary.validRecords.isNotEmpty()) {
        val sampleCount = minOf(3, summary.validRecords.size)
        Text(
          text = stringResource(R.string.csv_sample_records, sampleCount),
          style = MaterialTheme.typography.labelLarge,
          color = neo.textPrimary,
        )
        summary.validRecords.take(3).forEach { row ->
          val phoneText = row.mobileNumber.ifBlank { stringResource(R.string.csv_empty_mobile_tag) }
          Text(
            text = "• ${row.displayName} — $phoneText",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(StatusWarningBg, MaterialTheme.shapes.small)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(imageVector = Icons.Filled.Warning, contentDescription = null, tint = StatusWarning)
        Text(
          text = stringResource(R.string.csv_do_not_close),
          style = MaterialTheme.typography.bodyMedium,
          color = StatusWarning,
          fontWeight = FontWeight.Medium,
        )
      }

      Button(
        onClick = onConfirmImport,
        enabled =
          isOnline &&
            summary.validRecords.isNotEmpty() &&
            !importProgress.isImporting &&
            !importProgress.isCompleted,
        colors = ButtonDefaults.buttonColors(containerColor = neo.accentPrimary),
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("csv_confirm_import_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.CloudUpload,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.csv_confirm_import))
      }

      if (importProgress.failedBatches.isNotEmpty() && !importProgress.isImporting) {
        OutlinedButton(
          onClick = onRetryFailedBatches,
          enabled = isOnline,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
          Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.csv_retry_failed_count, importProgress.failedBatches.size))
        }
      }
    }
  }
}

@Composable
private fun PreviewMetricRow(label: String, value: String) {
  val neo = LocalNeoColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium)
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = neo.textPrimary,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun CsvImportProgressCard(
  progress: CsvImportProgress,
  onRetryFailed: () -> Unit,
) {
  val bgColor =
    when {
      progress.isCompleted -> StatusSuccessBg
      progress.errorMessage != null -> StatusErrorBg
      else -> StatusInfoBg
    }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("csv_progress_card"),
    colors = CardDefaults.cardColors(containerColor = bgColor),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector =
            when {
              progress.isCompleted -> Icons.Filled.CheckCircle
              progress.errorMessage != null -> Icons.Filled.Error
              else -> Icons.Filled.CloudUpload
            },
          contentDescription = null,
          tint =
            when {
              progress.isCompleted -> StatusSuccess
              progress.errorMessage != null -> StatusError
              else -> LocalNeoColors.current.accentPrimary
            },
        )
        Text(
          text =
            when {
              progress.isImporting ->
                stringResource(
                  R.string.csv_uploading_batches,
                  progress.completedBatches,
                  progress.totalBatches,
                )
              progress.isCompleted -> stringResource(R.string.csv_import_completed)
              else -> stringResource(R.string.csv_import_partial_failed)
            },
          style = MaterialTheme.typography.titleMedium,
          color = LocalNeoColors.current.textPrimary,
        )
      }

      if (progress.totalBatches > 0) {
        val ratio =
          (progress.completedBatches.toFloat() / progress.totalBatches.toFloat()).coerceIn(0f, 1f)
        LinearProgressIndicator(
          progress = { ratio },
          modifier = Modifier.fillMaxWidth().height(8.dp),
        )
      }

      Text(
        text =
          stringResource(
            R.string.csv_import_progress_summary,
            progress.importedCount,
            progress.totalToImport,
            progress.preservedMobileCount,
          ),
        style = MaterialTheme.typography.bodyMedium,
      )

      if (!progress.errorMessage.isNullOrBlank()) {
        Text(
          text = progress.errorMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = StatusError,
        )
      }

      if (progress.failedBatches.isNotEmpty() && !progress.isImporting) {
        Button(
          onClick = onRetryFailed,
          colors = ButtonDefaults.buttonColors(containerColor = StatusError),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.csv_retry_failed_button))
        }
      }
    }
  }
}
