package com.example.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.IntentCompat
import com.example.R
import com.example.config.AppConfig
import com.example.config.LanguageManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File
import java.io.FileInputStream

sealed interface PackageInstallStartResult {
  data class SessionStarted(val sessionId: Int) : PackageInstallStartResult

  data object RequiresUnknownSourcesPermission : PackageInstallStartResult

  data class FallbackRequired(val reason: String) : PackageInstallStartResult

  data class VerificationFailed(val message: String) : PackageInstallStartResult
}

sealed interface PackageInstallEvent {
  data class PendingUserAction(
    val sessionId: Int,
    val confirmIntent: Intent?,
    val apkPath: String?,
  ) : PackageInstallEvent

  data class Succeeded(
    val sessionId: Int,
    val apkPath: String?,
  ) : PackageInstallEvent

  data class Cancelled(
    val sessionId: Int,
    val apkPath: String?,
    val message: String?,
  ) : PackageInstallEvent

  data class Failed(
    val sessionId: Int,
    val status: Int,
    val message: String?,
    val apkPath: String?,
    val canFallbackToViewer: Boolean,
  ) : PackageInstallEvent
}

object PackageUpdateResultBus {
  private val _events = MutableSharedFlow<PackageInstallEvent>(extraBufferCapacity = 16)
  val events: SharedFlow<PackageInstallEvent> = _events.asSharedFlow()

  fun emit(event: PackageInstallEvent) {
    _events.tryEmit(event)
  }

  fun parseIntentToEvent(intent: Intent): PackageInstallEvent {
    val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
    val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
    val apkPath = intent.getStringExtra(PackageUpdateInstaller.EXTRA_APK_PATH)

    return when (status) {
      PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        val confirmIntent =
          IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
        PackageInstallEvent.PendingUserAction(
          sessionId = sessionId,
          confirmIntent = confirmIntent,
          apkPath = apkPath,
        )
      }
      PackageInstaller.STATUS_SUCCESS -> {
        PackageInstallEvent.Succeeded(sessionId = sessionId, apkPath = apkPath)
      }
      PackageInstaller.STATUS_FAILURE_ABORTED -> {
        PackageInstallEvent.Cancelled(
          sessionId = sessionId,
          apkPath = apkPath,
          message = statusMessage,
        )
      }
      else -> {
        // Any OS/OEM rejection, conflict, blocked, or invalid session status safely falls back to verified viewer when appropriate
        val fallbackAllowed =
          status != PackageInstaller.STATUS_FAILURE_INCOMPATIBLE &&
            status != PackageInstaller.STATUS_FAILURE_STORAGE
        PackageInstallEvent.Failed(
          sessionId = sessionId,
          status = status,
          message = statusMessage,
          apkPath = apkPath,
          canFallbackToViewer = fallbackAllowed,
        )
      }
    }
  }
}

class PackageUpdateResultReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent == null) return
    val event = PackageUpdateResultBus.parseIntentToEvent(intent)
    if (event is PackageInstallEvent.Succeeded) {
      // Only delete the downloaded APK after PackageInstaller confirms STATUS_SUCCESS.
      event.apkPath?.let { path ->
        runCatching {
          val file = File(path)
          if (file.exists()) file.delete()
        }
      }
    }
    PackageUpdateResultBus.emit(event)
  }
}

interface PackageUpdateSessionGateway {
  fun supportsSelfUpdateSession(sdkInt: Int = Build.VERSION.SDK_INT): Boolean

  fun canRequestPackageInstalls(): Boolean

  fun abandonStaleSessions()

  fun startSelfUpdateSession(
    verifiedApk: ApkDownloadAndVerifyResult.ReadyToInstall
  ): PackageInstallStartResult
}

class PackageUpdateInstaller(
  context: Context,
  private val updateRepository: GitHubUpdateRepository,
) : PackageUpdateSessionGateway {

  private val appContext = context.applicationContext

  override fun supportsSelfUpdateSession(sdkInt: Int): Boolean {
    return sdkInt >= Build.VERSION_CODES.S
  }

  override fun canRequestPackageInstalls(): Boolean {
    return updateRepository.canInstallPackages()
  }

  override fun abandonStaleSessions() {
    runCatching {
      val packageInstaller = appContext.packageManager.packageInstaller
      packageInstaller.mySessions.forEach { info ->
        runCatching { packageInstaller.abandonSession(info.sessionId) }
      }
    }
  }

  override fun startSelfUpdateSession(
    verifiedApk: ApkDownloadAndVerifyResult.ReadyToInstall
  ): PackageInstallStartResult {
    // Always re-verify the APK on disk before opening an install session (never install unverified APKs).
    val reVerification =
      GitHubUpdateRepository.verifyDownloadedApk(
        apkFile = verifiedApk.apkFile,
        expectedPackageName = appContext.packageName,
        currentVersionCode = AppConfig.versionCode.toLong(),
        installedSigners = GitHubUpdateRepository.getInstalledSigningSha256(appContext),
        packageManager = appContext.packageManager,
        context = appContext,
        computedSha256Hex = verifiedApk.sha256Hex,
      )
    if (reVerification is ApkDownloadAndVerifyResult.Failed) {
      return PackageInstallStartResult.VerificationFailed(reVerification.message)
    }

    if (!canRequestPackageInstalls()) {
      return PackageInstallStartResult.RequiresUnknownSourcesPermission
    }

    if (!supportsSelfUpdateSession()) {
      return PackageInstallStartResult.FallbackRequired(
        LanguageManager.getString(appContext, R.string.update_fallback_legacy_api)
      )
    }

    return commitPackageInstallerSession(verifiedApk.apkFile)
  }

  private fun commitPackageInstallerSession(apkFile: File): PackageInstallStartResult {
    val packageInstaller = appContext.packageManager.packageInstaller
    abandonStaleSessions()

    var sessionId = -1
    var session: PackageInstaller.Session? = null
    return try {
      val params =
        PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
          setAppPackageName(appContext.packageName)
          setSize(apkFile.length())
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
          }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
          }
        }

      sessionId = packageInstaller.createSession(params)
      session = packageInstaller.openSession(sessionId)

      session.openWrite("base.apk", 0, apkFile.length()).use { out ->
        FileInputStream(apkFile).use { input ->
          val buffer = ByteArray(16 * 1024)
          var read: Int
          while (input.read(buffer).also { read = it } != -1) {
            out.write(buffer, 0, read)
          }
          out.flush()
          session.fsync(out)
        }
      }

      val callbackIntent =
        Intent(appContext, PackageUpdateResultReceiver::class.java).apply {
          action = ACTION_PACKAGE_UPDATE_RESULT
          putExtra(EXTRA_APK_PATH, apkFile.absolutePath)
        }
      val pendingFlags =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
          PendingIntent.FLAG_UPDATE_CURRENT
        }
      val pendingIntent =
        PendingIntent.getBroadcast(appContext, sessionId, callbackIntent, pendingFlags)

      session.commit(pendingIntent.intentSender)
      session.close()
      session = null
      PackageInstallStartResult.SessionStarted(sessionId)
    } catch (e: Exception) {
      runCatching { session?.abandon() }
      if (sessionId != -1) {
        runCatching { packageInstaller.abandonSession(sessionId) }
      }
      PackageInstallStartResult.FallbackRequired(
        e.localizedMessage ?: LanguageManager.getString(appContext, R.string.update_installer_open_failed)
      )
    } finally {
      runCatching { session?.close() }
    }
  }

  companion object {
    const val ACTION_PACKAGE_UPDATE_RESULT = "com.example.action.PACKAGE_UPDATE_RESULT"
    const val EXTRA_APK_PATH = "extra_apk_path"
  }
}
