package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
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
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UpdateDialogUiState

@Composable
fun UpdateDialog(
  state: UpdateDialogUiState,
  onDismiss: () -> Unit,
  onDownload: (GitHubReleaseInfo) -> Unit,
  canInstallPackages: () -> Boolean,
  onOpenUnknownSources: () -> Unit,
  onInstallVerifiedApk: () -> Unit,
) {
  if (!state.isVisible) return
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasInstallPermission by remember(state.isVisible, state.verifiedApk) {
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
            color = MaterialTheme.colorScheme.error,
          )
        }

        val readyApk = state.verifiedApk
        if (readyApk != null) {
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
            enabled = !state.isDownloading && availableRelease.apkDownloadUrl != null,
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
        enabled = !state.isDownloading,
        modifier = Modifier.heightIn(min = 48.dp).testTag("update_not_now_button"),
      ) {
        Text(stringResource(R.string.update_not_now_continue))
      }
    },
  )
}
