package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.config.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class GitHubReleaseInfo(
  val tagName: String,
  val versionName: String,
  val releaseTitle: String,
  val releaseNotes: String,
  val apkDownloadUrl: String?,
  val apkFileName: String?,
  val apkSizeBytes: Long,
)

sealed interface UpdateCheckResult {
  data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult

  data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult

  data class NotConfigured(val message: String) : UpdateCheckResult

  data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadAndVerifyResult {
  data class ReadyToInstall(val apkFile: File, val versionName: String, val versionCode: Long) :
    ApkDownloadAndVerifyResult

  data class Failed(val message: String) : ApkDownloadAndVerifyResult
}

class GitHubUpdateRepository(
  private val context: Context,
  private val networkMonitor: NetworkMonitor,
) {
  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .writeTimeout(60, TimeUnit.SECONDS)
      .build()

  suspend fun checkLatestRelease(): UpdateCheckResult {
    if (!AppConfig.isGitHubConfigured()) {
      return UpdateCheckResult.NotConfigured(
        "GitHub Repository හිමිකරුගේ නම (GITHUB_OWNER) සකසා නොමැත. Public GitHub Releases නොමැතිව Update පරීක්ෂාව ක්‍රියා නොකරයි."
      )
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return UpdateCheckResult.Error("අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න.")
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
              404 ->
                UpdateCheckResult.Error(
                  "GitHub Public Release එකක් හමු නොවීය (404). Repository සහ Release Public බව තහවුරු කරන්න."
                )
              403 ->
                UpdateCheckResult.Error("GitHub API සීමාව ඉක්මවා ඇත (403). මොහොතකින් නැවත උත්සාහ කරන්න.")
              else ->
                UpdateCheckResult.Error("යාවත්කාලීන පරීක්ෂාව අසාර්ථක විය (HTTP ${response.code}).")
            }
          }

          val bodyString = response.body?.string().orEmpty()
          val release =
            parseLatestReleaseJson(bodyString)
              ?: return@withContext UpdateCheckResult.Error("GitHub Release දත්ත කියවීමට නොහැකි විය.")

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
        UpdateCheckResult.Error("යාවත්කාලීන පරීක්ෂා කිරීමේදී දෝෂයක් ඇති විය: ${e.localizedMessage ?: ""}")
      }
    }
  }

  suspend fun downloadAndVerifyApk(
    release: GitHubReleaseInfo,
    onProgress: (Float) -> Unit,
  ): ApkDownloadAndVerifyResult {
    val downloadUrl =
      release.apkDownloadUrl
        ?: return ApkDownloadAndVerifyResult.Failed("මෙම Release එකේ APK ගොනුවක් අමුණා නොමැත.")

    if (!networkMonitor.isCurrentlyOnline()) {
      return ApkDownloadAndVerifyResult.Failed("අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න.")
    }

    return withContext(Dispatchers.IO) {
      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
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
              "APK බාගත කිරීම අසාර්ථක විය (HTTP ${response.code})."
            )
          }
          val body =
            response.body
              ?: return@withContext ApkDownloadAndVerifyResult.Failed("APK දත්ත හිස්ය.")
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

        val verification =
          verifyDownloadedApk(
            apkFile = targetApk,
            expectedPackageName = context.packageName,
            currentVersionCode = AppConfig.versionCode.toLong(),
            installedSigners = getInstalledSigningSha256(context),
            packageManager = context.packageManager,
          )
        if (verification is ApkDownloadAndVerifyResult.Failed) {
          targetApk.delete()
        }
        verification
      } catch (e: Exception) {
        targetApk.delete()
        ApkDownloadAndVerifyResult.Failed(
          "APK බාගත කිරීමේදී දෝෂයක් ඇති විය: ${e.localizedMessage ?: "නොදන්නා දෝෂයකි"}"
        )
      }
    }
  }

  fun canInstallPackages(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun createUnknownSourcesSettingsIntent(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun createInstallIntent(apkFile: File): Intent {
    val contentUri =
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  companion object {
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

        val assets = json.optJSONArray("assets")
        if (assets != null) {
          val apkCandidates = mutableListOf<Triple<String, String, Long>>()
          for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "")
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
              apkCandidates.add(Triple(name, url, asset.optLong("size", 0L)))
            }
          }
          val preferred =
            apkCandidates.firstOrNull { (name, _, _) ->
              !name.contains("unsigned", ignoreCase = true) &&
                name.contains("kegalle", ignoreCase = true)
            }
              ?: apkCandidates.firstOrNull { (name, _, _) ->
                !name.contains("unsigned", ignoreCase = true)
              }
              ?: apkCandidates.firstOrNull()
          if (preferred != null) {
            apkName = preferred.first
            apkUrl = preferred.second
            apkSize = preferred.third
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
        )
      } catch (_: Exception) {
        null
      }
    }

    /**
     * Compares dotted semantic versions like "1.1.2" vs "1.1.1".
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
    ): ApkDownloadAndVerifyResult {
      if (!apkFile.exists() || apkFile.length() < 1024L) {
        return ApkDownloadAndVerifyResult.Failed("බාගත කළ APK ගොනුව වලංගු නොවේ (Invalid APK).")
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
          ?: return ApkDownloadAndVerifyResult.Failed("APK ගොනුව කියවීමට නොහැකි විය (Corrupted or invalid APK).")

      if (archiveInfo.packageName != expectedPackageName) {
        return ApkDownloadAndVerifyResult.Failed(
          "APK පැකේජ නාමය නොගැළපේ (${archiveInfo.packageName}). ස්ථාපනය අවහිර කරන ලදී."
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
          "අනුවාද අවපාතනය (Version Downgrade) අවහිර කරන ලදී. නව අනුවාද කේතය ($archiveVersionCode) වත්මන් කේතයට ($currentVersionCode) වඩා වැඩි විය යුතුය."
        )
      }

      if (installedSigners.isNotEmpty()) {
        val archiveSigners = extractSignerSha256(archiveInfo)
        if (archiveSigners.isEmpty() || archiveSigners.intersect(installedSigners).isEmpty()) {
          return ApkDownloadAndVerifyResult.Failed(
            "APK අත්සන (Signing Key) නොගැළපේ! වෙනත් Keystore එකකින් Sign කළ APK එකක් ස්ථාපනය කළ නොහැක."
          )
        }
      }

      return ApkDownloadAndVerifyResult.ReadyToInstall(
        apkFile = apkFile,
        versionName = archiveInfo.versionName ?: "",
        versionCode = archiveVersionCode,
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
