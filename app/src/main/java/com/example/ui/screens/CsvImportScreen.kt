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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.csv.CsvImportProgress
import com.example.csv.CsvParseResult
import com.example.csv.CsvPreviewSummary
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.PoliceNavy
import com.example.ui.theme.PoliceRoyalBlue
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
  val context = LocalContext.current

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
            containerColor = PoliceRoyalBlue,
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
              text = "CSV ආකෘතිය සහ දත්ත ආරක්ෂාව",
              style = MaterialTheme.typography.titleMedium,
              color = PoliceNavy,
            )
            Text(
              text =
                "• අවශ්‍ය Columns: \"Rank Reg.No Name\" සහ \"Mobile Number\" පමණි.\n" +
                  "• ID, NIC Number, Branch, Duty Detail, Status හෝ වෙනත් Columns Cloud වෙත Save නොවේ.\n" +
                  "• Mobile Number හි 0 හා +94 අගයන් Text ලෙසම සුරැකේ.\n" +
                  "• CSV හි Mobile Number හිස් නම් දැනට පවතින වලංගු අංකය මකා නොදැමේ.",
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
              colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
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
              Text("CSV ගොනුව පරීක්ෂා වෙමින් පවතී…", style = MaterialTheme.typography.titleMedium)
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
          }
        }

        when (parseResult) {
          is CsvParseResult.Error -> {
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
                  text = parseResult.message,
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
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(imageVector = Icons.Filled.Description, contentDescription = null, tint = PoliceNavy)
        Text(
          text = "Import පෙරදසුන (Preview)",
          style = MaterialTheme.typography.titleMedium,
          color = PoliceNavy,
        )
      }

      HorizontalDivider()

      PreviewMetricRow("මුළු පේළි (Total Records)", summary.totalRows.toString())
      PreviewMetricRow("වලංගු අද්විතීය වාර්තා (Valid Records)", summary.validRecords.size.toString())
      PreviewMetricRow("හිස් දුරකථන අංක (Missing Mobile Numbers)", summary.missingMobileCount.toString())
      PreviewMetricRow("හිස් නම් (Missing Names)", summary.missingNameCount.toString())
      PreviewMetricRow("ද්විත්ව නම් (Duplicate Names)", summary.duplicateNameCount.toString())
      PreviewMetricRow("අවලංගු වාර්තා (Invalid Records)", summary.invalidRecordsCount.toString())

      if (summary.ignoredExtraColumns.isNotEmpty()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(StatusInfoBg, MaterialTheme.shapes.small)
              .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(imageVector = Icons.Filled.Warning, contentDescription = null, tint = PoliceNavy)
          Text(
            text =
              "නොසලකා හරින ලද අමතර Columns (Save නොවේ): ${summary.ignoredExtraColumns.joinToString(", ")}",
            style = MaterialTheme.typography.bodyMedium,
            color = PoliceNavy,
          )
        }
      }

      if (summary.validRecords.isNotEmpty()) {
        Text(
          text = "නියැදි වාර්තා (පළමු ${minOf(3, summary.validRecords.size)}):",
          style = MaterialTheme.typography.labelLarge,
          color = PoliceNavy,
        )
        summary.validRecords.take(3).forEach { row ->
          Text(
            text = "• ${row.displayName} — ${row.mobileNumber.ifBlank { "(අංකය හිස්)" }}",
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
        colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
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
          Text("අසාර්ථක කොටස් (${importProgress.failedBatches.size}) නැවත උත්සාහ කරන්න")
        }
      }
    }
  }
}

@Composable
private fun PreviewMetricRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium)
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = PoliceNavy,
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
              else -> PoliceNavy
            },
        )
        Text(
          text =
            when {
              progress.isImporting ->
                "Cloud වෙත Upload වෙමින් පවතී (${progress.completedBatches}/${progress.totalBatches} කණ්ඩායම්)..."
              progress.isCompleted -> "CSV Import සාර්ථකව අවසන් විය!"
              else -> "CSV Import අර්ධ වශයෙන් අසාර්ථක විය"
            },
          style = MaterialTheme.typography.titleMedium,
          color = PoliceNavy,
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
          "සුරකින ලද සම්බන්ධතා: ${progress.importedCount} / ${progress.totalToImport}\n" +
            "සුරැකුණු පැරණි දුරකථන අංක (Preserved): ${progress.preservedMobileCount}",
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
          Text("අසාර්ථක කොටස් නැවත Import කරන්න")
        }
      }
    }
  }
}
