package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.R
import com.example.config.AppConfig
import com.example.config.LanguageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class GitHubReleaseInfo(
  val tagName: String,
  val versionName: String,
  val releaseTitle: String,
  val releaseNotes: String,
  val apkDownloadUrl: String?,
  val apkFileName: String?,
  val apkSizeBytes: Long,
  val sha256DownloadUrl: String? = null,
  val sha256FileName: String? = null,
)

sealed interface UpdateCheckResult {
  data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult

  data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult

  data class NotConfigured(val message: String) : UpdateCheckResult

  data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadAndVerifyResult {
  data class ReadyToInstall(
    val apkFile: File,
    val versionName: String,
    val versionCode: Long,
    val sha256Hex: String? = null,
  ) : ApkDownloadAndVerifyResult

  data class Failed(val message: String) : ApkDownloadAndVerifyResult
}

class GitHubUpdateRepository(
  private val context: Context,
  private val networkMonitor: NetworkMonitor,
) {
  private val appContext = context.applicationContext
  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .writeTimeout(60, TimeUnit.SECONDS)
      .build()

  private fun str(resId: Int, vararg args: Any): String =
    LanguageManager.getString(appContext, resId, *args)

  suspend fun checkLatestRelease(): UpdateCheckResult {
    if (!AppConfig.isGitHubConfigured()) {
      return UpdateCheckResult.NotConfigured(str(R.string.update_github_not_configured))
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return UpdateCheckResult.Error(str(R.string.error_check_internet))
    }

    return withContext(Dispatchers.IO) {
      val url =
        "https://api.github.com/repos/${AppConfig.githubOwner}/${AppConfig.githubRepo}/releases/latest"
      val request =
        Request.Builder()
          .url(url)
          .header("Accept", "application/vnd.github+json")
          .header("User-Agent", "KegallePoliceContacts/${AppConfig.versionName}")
          .build()

      try {
        httpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            return@withContext when (response.code) {
              404 -> UpdateCheckResult.Error(str(R.string.update_not_found_404))
              403 -> UpdateCheckResult.Error(str(R.string.update_rate_limit_403))
              else -> UpdateCheckResult.Error(str(R.string.update_check_http_error, response.code))
            }
          }

          val bodyString = response.body?.string().orEmpty()
          val release =
            parseLatestReleaseJson(bodyString)
              ?: return@withContext UpdateCheckResult.Error(str(R.string.update_parse_error))

          val comparison = compareSemanticVersions(release.versionName, AppConfig.versionName)
          if (comparison > 0) {
            UpdateCheckResult.UpdateAvailable(release)
          } else {
            UpdateCheckResult.UpToDate(
              currentVersion = AppConfig.versionName,
              latestVersion = release.versionName,
            )
          }
        }
      } catch (e: Exception) {
        val base = str(R.string.update_check_failed)
        val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
        UpdateCheckResult.Error(if (detail != null) "$base ($detail)" else base)
      }
    }
  }

  suspend fun downloadAndVerifyApk(
    release: GitHubReleaseInfo,
    onProgress: (Float) -> Unit,
    onVerifying: () -> Unit = {},
  ): ApkDownloadAndVerifyResult {
    val downloadUrl =
      release.apkDownloadUrl
        ?: return ApkDownloadAndVerifyResult.Failed(str(R.string.update_no_apk_asset))

    if (!networkMonitor.isCurrentlyOnline()) {
      return ApkDownloadAndVerifyResult.Failed(str(R.string.error_check_internet))
    }

    return withContext(Dispatchers.IO) {
      val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
      val targetApk = File(updatesDir, "kegalle-contacts-update.apk")
      if (targetApk.exists()) {
        targetApk.delete()
      }

      val request =
        Request.Builder()
          .url(downloadUrl)
          .header("User-Agent", "KegallePoliceContacts/${AppConfig.versionName}")
          .build()

      try {
        httpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            return@withContext ApkDownloadAndVerifyResult.Failed(
              str(R.string.update_download_http_error, response.code)
            )
          }
          val body =
            response.body
              ?: return@withContext ApkDownloadAndVerifyResult.Failed(
                str(R.string.update_download_empty)
              )
          val totalBytes = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes

          body.byteStream().use { input ->
            FileOutputStream(targetApk).use { output ->
              val buffer = ByteArray(8192)
              var downloaded = 0L
              var read: Int
              while (input.read(buffer).also { read = it } != -1) {
                output.write(buffer, 0, read)
                downloaded += read
                if (totalBytes > 0) {
                  onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                }
              }
              output.flush()
            }
          }
        }

        onVerifying()
        val actualSha256 = computeFileSha256Hex(targetApk)
        if (!release.sha256DownloadUrl.isNullOrBlank()) {
          val expectedShaContent = fetchChecksumText(release.sha256DownloadUrl)
          if (!verifySha256Digest(targetApk, expectedShaContent)) {
            targetApk.delete()
            return@withContext ApkDownloadAndVerifyResult.Failed(
              str(R.string.update_sha256_mismatch)
            )
          }
        }

        val verification =
          verifyDownloadedApk(
            apkFile = targetApk,
            expectedPackageName = appContext.packageName,
            currentVersionCode = AppConfig.versionCode.toLong(),
            installedSigners = getInstalledSigningSha256(appContext),
            packageManager = appContext.packageManager,
            context = appContext,
            computedSha256Hex = actualSha256,
          )
        if (verification is ApkDownloadAndVerifyResult.Failed) {
          targetApk.delete()
        }
        verification
      } catch (e: Exception) {
        targetApk.delete()
        val base = str(R.string.update_download_failed)
        val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
        ApkDownloadAndVerifyResult.Failed(if (detail != null) "$base ($detail)" else base)
      }
    }
  }

  private fun fetchChecksumText(shaUrl: String): String? {
    return try {
      val req =
        Request.Builder()
          .url(shaUrl)
          .header("User-Agent", "KegallePoliceContacts/${AppConfig.versionName}")
          .build()
      httpClient.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) resp.body?.string() else null
      }
    } catch (_: Exception) {
      null
    }
  }

  fun canInstallPackages(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      appContext.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun createUnknownSourcesSettingsIntent(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${appContext.packageName}"),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun createInstallIntent(apkFile: File): Intent {
    val contentUri =
      FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", apkFile)
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  companion object {
    private val SHA256_HEX_REGEX = Regex("\\b([a-fA-F0-9]{64})\\b")

    fun parseLatestReleaseJson(jsonString: String): GitHubReleaseInfo? {
      return try {
        val json = JSONObject(jsonString)
        val tagName = json.optString("tag_name", "").trim()
        if (tagName.isEmpty()) return null
        val normalizedVersion = tagName.removePrefix("v").removePrefix("V").trim()
        val title = json.optString("name", tagName).ifBlank { tagName }
        val notes = json.optString("body", "").trim()

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        var shaUrl: String? = null
        var shaName: String? = null

        val assets = json.optJSONArray("assets")
        if (assets != null) {
          val apkCandidates = mutableListOf<Triple<String, String, Long>>()
          val shaCandidates = mutableListOf<Pair<String, String>>()
          for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "")
            if (url.isBlank()) continue
            if (name.endsWith(".apk", ignoreCase = true)) {
              apkCandidates.add(Triple(name, url, asset.optLong("size", 0L)))
            } else if (name.endsWith(".sha256", ignoreCase = true)) {
              shaCandidates.add(name to url)
            }
          }
          val preferredApk =
            apkCandidates.firstOrNull { (name, _, _) ->
              !name.contains("unsigned", ignoreCase = true) &&
                name.contains("kegalle", ignoreCase = true)
            }
              ?: apkCandidates.firstOrNull { (name, _, _) ->
                !name.contains("unsigned", ignoreCase = true)
              }
              ?: apkCandidates.firstOrNull()
          if (preferredApk != null) {
            apkName = preferredApk.first
            apkUrl = preferredApk.second
            apkSize = preferredApk.third
            val matchingSha =
              shaCandidates.firstOrNull { (name, _) ->
                name.equals("$apkName.sha256", ignoreCase = true)
              } ?: shaCandidates.firstOrNull()
            if (matchingSha != null) {
              shaName = matchingSha.first
              shaUrl = matchingSha.second
            }
          }
        }

        GitHubReleaseInfo(
          tagName = tagName,
          versionName = normalizedVersion,
          releaseTitle = title,
          releaseNotes = notes,
          apkDownloadUrl = apkUrl,
          apkFileName = apkName,
          apkSizeBytes = apkSize,
          sha256DownloadUrl = shaUrl,
          sha256FileName = shaName,
        )
      } catch (_: Exception) {
        null
      }
    }

    fun parseSha256Text(checksumContent: String): String? {
      val match = SHA256_HEX_REGEX.find(checksumContent.trim()) ?: return null
      return match.groupValues[1].lowercase(Locale.ROOT)
    }

    fun computeFileSha256Hex(file: File): String {
      val md = MessageDigest.getInstance("SHA-256")
      FileInputStream(file).use { input ->
        val buffer = ByteArray(8192)
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
          md.update(buffer, 0, read)
        }
      }
      return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifySha256Digest(file: File, expectedChecksumText: String?): Boolean {
      if (!file.exists() || expectedChecksumText.isNullOrBlank()) return false
      val expectedHex = parseSha256Text(expectedChecksumText) ?: return false
      val actualHex = computeFileSha256Hex(file)
      return actualHex.equals(expectedHex, ignoreCase = true)
    }

    /**
     * Compares dotted semantic versions like "1.3.0" vs "1.2.1".
     * Returns > 0 if latest > current, 0 if equal, < 0 if downgrade.
     */
    fun compareSemanticVersions(latest: String, current: String): Int {
      val a =
        latest
          .removePrefix("v")
          .removePrefix("V")
          .split(".", "-", "_")
          .mapNotNull { seg -> seg.takeWhile { it.isDigit() }.toIntOrNull() }
      val b =
        current
          .removePrefix("v")
          .removePrefix("V")
          .split(".", "-", "_")
          .mapNotNull { seg -> seg.takeWhile { it.isDigit() }.toIntOrNull() }
      val maxLen = maxOf(a.size, b.size)
      for (i in 0 until maxLen) {
        val va = a.getOrElse(i) { 0 }
        val vb = b.getOrElse(i) { 0 }
        if (va != vb) return va.compareTo(vb)
      }
      return 0
    }

    @Suppress("DEPRECATION")
    fun verifyDownloadedApk(
      apkFile: File,
      expectedPackageName: String,
      currentVersionCode: Long,
      installedSigners: Set<String>,
      packageManager: PackageManager,
      context: Context? = null,
      computedSha256Hex: String? = null,
    ): ApkDownloadAndVerifyResult {
      fun msg(resId: Int, fallback: String, vararg args: Any): String {
        return context?.let { LanguageManager.getString(it, resId, *args) } ?: fallback
      }

      if (!apkFile.exists() || apkFile.length() < 1024L) {
        return ApkDownloadAndVerifyResult.Failed(
          msg(R.string.update_invalid_apk, "Downloaded APK file is invalid.")
        )
      }

      val flags =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          PackageManager.GET_SIGNING_CERTIFICATES
        } else {
          PackageManager.GET_SIGNATURES
        }

      val archiveInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          packageManager.getPackageArchiveInfo(
            apkFile.absolutePath,
            PackageManager.PackageInfoFlags.of(flags.toLong()),
          )
        } else {
          packageManager.getPackageArchiveInfo(apkFile.absolutePath, flags)
        }
          ?: return ApkDownloadAndVerifyResult.Failed(
            msg(R.string.update_corrupted_apk, "Downloaded APK file could not be read.")
          )

      if (archiveInfo.packageName != expectedPackageName) {
        return ApkDownloadAndVerifyResult.Failed(
          msg(
            R.string.update_wrong_package,
            "APK package name mismatch (${archiveInfo.packageName}).",
            archiveInfo.packageName,
          )
        )
      }

      val archiveVersionCode =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          archiveInfo.longVersionCode
        } else {
          archiveInfo.versionCode.toLong()
        }

      if (archiveVersionCode <= currentVersionCode) {
        return ApkDownloadAndVerifyResult.Failed(
          msg(
            R.string.update_downgrade_blocked,
            "Version downgrade blocked ($archiveVersionCode <= $currentVersionCode).",
            archiveVersionCode,
            currentVersionCode,
          )
        )
      }

      if (installedSigners.isNotEmpty()) {
        val archiveSigners = extractSignerSha256(archiveInfo)
        if (archiveSigners.isEmpty() || archiveSigners.intersect(installedSigners).isEmpty()) {
          return ApkDownloadAndVerifyResult.Failed(
            msg(R.string.update_wrong_signature, "APK signing certificate mismatch.")
          )
        }
      }

      return ApkDownloadAndVerifyResult.ReadyToInstall(
        apkFile = apkFile,
        versionName = archiveInfo.versionName ?: "",
        versionCode = archiveVersionCode,
        sha256Hex = computedSha256Hex,
      )
    }

    @Suppress("DEPRECATION")
    fun getInstalledSigningSha256(context: Context): Set<String> {
      return try {
        val pm = context.packageManager
        val info =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
              context.packageName,
              PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
            )
          } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
          } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
          }
        extractSignerSha256(info)
      } catch (_: Exception) {
        emptySet()
      }
    }

    @Suppress("DEPRECATION")
    private fun extractSignerSha256(packageInfo: PackageInfo): Set<String> {
      val signatures =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          packageInfo.signingInfo?.apkContentsSigners ?: packageInfo.signatures
        } else {
          packageInfo.signatures
        } ?: return emptySet()

      val md = MessageDigest.getInstance("SHA-256")
      return signatures
        .map { sig ->
          md.digest(sig.toByteArray()).joinToString(":") { "%02X".format(it) }
        }
        .toSet()
    }
  }
}
