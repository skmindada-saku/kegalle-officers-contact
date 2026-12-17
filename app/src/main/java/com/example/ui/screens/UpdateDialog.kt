package com.example.ui.screens

import android.widget.Toast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.config.AppConfig
import com.example.config.LanguageManager
import com.example.data.GitHubReleaseInfo
import com.example.data.UpdateCheckResult
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UpdateDialogUiState
import com.example.ui.viewmodel.UpdateProgressStage

@Composable
fun UpdateDialog(
  state: UpdateDialogUiState,
  onDismiss: () -> Unit,
  onDownload: (GitHubReleaseInfo) -> Unit,
  canInstallPackages: () -> Boolean,
  onOpenUnknownSources: () -> Unit,
  onInstallVerifiedApk: () -> Unit,
  onRetry: () -> Unit = {},
) {
  if (!state.isVisible) return
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasInstallPermission by remember(state.isVisible, state.verifiedApk, state.stage) {
    mutableStateOf(canInstallPackages())
  }

  DisposableEffect(lifecycleOwner, state.isVisible) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasInstallPermission = canInstallPackages()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = neo.neoCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.SystemUpdate,
          contentDescription = null,
          tint = neo.accentPrimary,
        )
        Text(
          text = stringResource(R.string.title_updates),
          style = MaterialTheme.typography.titleLarge,
          color = neo.textPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("update_dialog_content"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text =
            "${stringResource(R.string.update_installed_version)}: v${AppConfig.versionName} (${AppConfig.versionCode})",
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textPrimary,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.testTag("update_installed_version"),
        )

        if (state.isChecking) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = neo.accentPrimary,
            )
            Text(
              stringResource(R.string.update_checking),
              style = MaterialTheme.typography.bodyMedium,
              color = neo.textSecondary,
            )
          }
        } else {
          when (val result = state.checkResult) {
            is UpdateCheckResult.UpdateAvailable -> {
              val release = result.release
              Text(
                text =
                  "${stringResource(R.string.update_latest_version)}: v${release.versionName} (${release.tagName})",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusSuccess,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("update_latest_version"),
              )
              Text(
                text = stringResource(R.string.update_available),
                style = MaterialTheme.typography.labelLarge,
                color = neo.accentPrimary,
              )
              if (release.releaseNotes.isNotBlank()) {
                Text(
                  text = "${stringResource(R.string.update_release_notes_header)}\n${release.releaseNotes}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = neo.textSecondary,
                  modifier = Modifier.testTag("update_release_notes"),
                )
              }
              Text(
                text = stringResource(R.string.update_verification_badges),
                style = MaterialTheme.typography.labelMedium,
                color = neo.textSecondary,
              )
            }
            is UpdateCheckResult.UpToDate -> {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = StatusSuccess,
                )
                Text(
                  text =
                    "${stringResource(R.string.update_not_available)} (${stringResource(R.string.update_latest_version)}: ${result.latestVersion})",
                  style = MaterialTheme.typography.bodyMedium,
                  color = StatusSuccess,
                )
              }
            }
            is UpdateCheckResult.NotConfigured -> {
              Text(
                text = result.message,
                style = MaterialTheme.typography.bodyMedium,
                color = neo.textSecondary,
              )
            }
            is UpdateCheckResult.Error -> {
              Text(
                text = result.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
              )
            }
            null -> Unit
          }
        }

        if (state.stage != UpdateProgressStage.IDLE && !state.isChecking) {
          UpdateStageStatusCard(state = state)
        }

        if (state.isDownloading) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val pct = (state.downloadProgress * 100).toInt()
            Text(
              text = stringResource(R.string.update_downloading, pct),
              style = MaterialTheme.typography.bodyMedium,
              color = neo.textPrimary,
            )
            LinearProgressIndicator(
              progress = { state.downloadProgress },
              color = neo.accentPrimary,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        if (!state.downloadError.isNullOrBlank()) {
          Text(
            text = state.downloadError,
            style = MaterialTheme.typography.bodyMedium,
            color = StatusError,
            modifier = Modifier.testTag("update_error_text"),
          )
        }

        val readyApk = state.verifiedApk
        if (readyApk != null && state.stage != UpdateProgressStage.COMPLETED) {
          Text(
            text =
              stringResource(
                R.string.update_verified_ready,
                readyApk.versionName,
                readyApk.versionCode,
              ),
            style = MaterialTheme.typography.bodyMedium,
            color = StatusSuccess,
            fontWeight = FontWeight.Medium,
          )
          if (!hasInstallPermission) {
            Text(
              text = stringResource(R.string.update_permission_notice),
              style = MaterialTheme.typography.bodyMedium,
              color = StatusWarning,
            )
          }
        }
      }
    },
    confirmButton = {
      val availableRelease = (state.checkResult as? UpdateCheckResult.UpdateAvailable)?.release
      when {
        state.isVerificationInProgress || state.isApplyingUpdate || state.isDownloading -> {
          // Operation actively progressing; prevent duplicate triggers
        }
        state.stage == UpdateProgressStage.COMPLETED -> Unit
        state.stage == UpdateProgressStage.FAILED && state.canRetry -> {
          Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = neo.accentPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("retry_update_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.update_retry_button))
          }
        }
        state.verifiedApk != null -> {
          Button(
            onClick = {
              val allowed = canInstallPackages()
              hasInstallPermission = allowed
              if (!allowed) {
                Toast.makeText(
                    context,
                    LanguageManager.getString(context, R.string.update_permission_toast),
                    Toast.LENGTH_LONG,
                  )
                  .show()
                onOpenUnknownSources()
              } else {
                onInstallVerifiedApk()
              }
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (hasInstallPermission) StatusSuccess else StatusWarning
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("install_update_button"),
          ) {
            Icon(
              imageVector =
                if (hasInstallPermission) Icons.Filled.InstallMobile
                else Icons.Filled.AdminPanelSettings,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (hasInstallPermission) stringResource(R.string.update_install)
              else stringResource(R.string.update_grant_permission)
            )
          }
        }
        availableRelease != null && !state.isChecking -> {
          Button(
            onClick = { onDownload(availableRelease) },
            enabled = !state.isBusy && availableRelease.apkDownloadUrl != null,
            colors = ButtonDefaults.buttonColors(containerColor = neo.accentPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("download_update_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.update_now_button))
          }
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !state.isDownloading && !state.isVerificationInProgress && !state.isApplyingUpdate,
        modifier = Modifier.heightIn(min = 48.dp).testTag("update_not_now_button"),
      ) {
        Text(
          if (state.stage == UpdateProgressStage.COMPLETED) stringResource(R.string.action_close)
          else stringResource(R.string.update_not_now_continue)
        )
      }
    },
  )
}

@Composable
private fun UpdateStageStatusCard(state: UpdateDialogUiState) {
  val neo = LocalNeoColors.current
  val (bgColor, fgColor, headline) =
    when (state.stage) {
      UpdateProgressStage.CHECKING ->
        Triple(neo.statusInfoBg, neo.accentPrimary, stringResource(R.string.update_stage_checking))
      UpdateProgressStage.DOWNLOADING ->
        Triple(
          neo.statusInfoBg,
          neo.accentPrimary,
          stringResource(R.string.update_stage_downloading, (state.downloadProgress * 100).toInt()),
        )
      UpdateProgressStage.VERIFYING ->
        Triple(neo.statusInfoBg, neo.accentPrimary, stringResource(R.string.update_stage_verifying))
      UpdateProgressStage.APPLYING_UPDATE ->
        Triple(neo.statusInfoBg, neo.accentPrimary, stringResource(R.string.update_stage_applying))
      UpdateProgressStage.REQUIRES_SYSTEM_CONFIRMATION ->
        Triple(
          neo.statusWarningBg,
          StatusWarning,
          stringResource(R.string.update_stage_requires_confirmation),
        )
      UpdateProgressStage.COMPLETED ->
        Triple(neo.statusSuccessBg, StatusSuccess, stringResource(R.string.update_stage_completed))
      UpdateProgressStage.FAILED ->
        Triple(neo.statusErrorBg, StatusError, stringResource(R.string.update_stage_failed))
      UpdateProgressStage.IDLE ->
        Triple(neo.statusInfoBg, neo.textSecondary, "")
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(bgColor)
        .padding(10.dp)
        .testTag("update_stage_banner"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      when (state.stage) {
        UpdateProgressStage.VERIFYING,
        UpdateProgressStage.APPLYING_UPDATE -> {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = fgColor,
          )
        }
        UpdateProgressStage.COMPLETED -> {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(18.dp),
          )
        }
        UpdateProgressStage.FAILED -> {
          Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(18.dp),
          )
        }
        else -> {
          Icon(
            imageVector = Icons.Filled.VerifiedUser,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Text(
        text = headline,
        style = MaterialTheme.typography.labelLarge,
        color = fgColor,
        fontWeight = FontWeight.Bold,
      )
    }

    if (state.stage == UpdateProgressStage.APPLYING_UPDATE) {
      Text(
        text = stringResource(R.string.update_applying_wait_notice),
        style = MaterialTheme.typography.bodySmall,
        color = neo.textSecondary,
      )
    } else if (!state.statusDetail.isNullOrBlank() && state.statusDetail != headline) {
      Text(
        text = state.statusDetail,
        style = MaterialTheme.typography.bodySmall,
        color = neo.textSecondary,
      )
    }
  }
}
