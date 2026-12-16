package com.example

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.Signature
import androidx.test.core.app.ApplicationProvider
import com.example.data.ApkDownloadAndVerifyResult
import com.example.data.GitHubUpdateRepository
import com.example.ui.viewmodel.UpdatePromptPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GitHubUpdateTest {

  @Test
  fun `parses GitHub latest release JSON with APK and SHA-256 checksum assets`() {
    val json =
      """
      {
        "tag_name": "v1.3.0",
        "name": "Release 1.3.0",
        "body": "Sinhala & English support, Registered Users directory, Update hardening",
        "assets": [
          {
            "name": "kegalle-police-contacts-v1.3.0.apk",
            "browser_download_url": "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.3.0/kegalle-police-contacts-v1.3.0.apk",
            "size": 10485760
          },
          {
            "name": "kegalle-police-contacts-v1.3.0.apk.sha256",
            "browser_download_url": "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.3.0/kegalle-police-contacts-v1.3.0.apk.sha256",
            "size": 98
          }
        ]
      }
      """.trimIndent()

    val info = GitHubUpdateRepository.parseLatestReleaseJson(json)
    assertNotNull(info)
    assertEquals("1.3.0", info!!.versionName)
    assertEquals("v1.3.0", info.tagName)
    assertEquals("kegalle-police-contacts-v1.3.0.apk", info.apkFileName)
    assertEquals("kegalle-police-contacts-v1.3.0.apk.sha256", info.sha256FileName)
    assertNotNull(info.sha256DownloadUrl)
    assertEquals(10485760L, info.apkSizeBytes)
  }

  @Test
  fun `semantic version comparison detects update, same version, and downgrade`() {
    assertTrue(GitHubUpdateRepository.compareSemanticVersions("1.3.0", "1.2.1") > 0)
    assertTrue(GitHubUpdateRepository.compareSemanticVersions("1.2.0", "1.1.9") > 0)
    assertEquals(0, GitHubUpdateRepository.compareSemanticVersions("1.3.0", "v1.3.0"))
    assertTrue(GitHubUpdateRepository.compareSemanticVersions("1.2.1", "1.3.0") < 0)
  }

  @Test
  fun `invalid or empty APK file is rejected`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tempFile = File(context.cacheDir, "invalid-test.apk").apply { writeText("not-an-apk") }

    val result =
      GitHubUpdateRepository.verifyDownloadedApk(
        apkFile = tempFile,
        expectedPackageName = "lk.police.kegallecontacts",
        currentVersionCode = 6L,
        installedSigners = emptySet(),
        packageManager = context.packageManager,
        context = context,
      )
    tempFile.delete()
    assertTrue(result is ApkDownloadAndVerifyResult.Failed)
  }

  @Test
  fun `sha256 checksum verification detects valid match and rejects tampered file`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sampleFile =
      File(context.cacheDir, "checksum-sample.bin").apply {
        writeBytes("KegallePoliceContacts-v1.3.0-Payload".toByteArray())
      }

    val computed = GitHubUpdateRepository.computeFileSha256Hex(sampleFile)
    assertEquals(64, computed.length)
    assertEquals(
      computed,
      GitHubUpdateRepository.parseSha256Text("$computed  kegalle-police-contacts-v1.3.0.apk\n"),
    )
    assertNull(GitHubUpdateRepository.parseSha256Text("invalid-checksum"))

    assertTrue(
      GitHubUpdateRepository.verifySha256Digest(
        sampleFile,
        "${computed.uppercase()}  kegalle-police-contacts-v1.3.0.apk",
      )
    )
    assertFalse(
      GitHubUpdateRepository.verifySha256Digest(
        sampleFile,
        "0000000000000000000000000000000000000000000000000000000000000000",
      )
    )
    sampleFile.delete()
  }

  @Test
  @Suppress("DEPRECATION")
  fun `verifyDownloadedApk rejects wrong package, version downgrade, and signing key mismatch`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val shadowPm = Shadows.shadowOf(context.packageManager)

    val wrongPkgApk =
      File(context.cacheDir, "wrong-pkg.apk").apply { writeBytes(ByteArray(2048) { 1 }) }
    shadowPm.setPackageArchiveInfo(
      wrongPkgApk.absolutePath,
      PackageInfo().apply {
        packageName = "com.attacker.fake"
        versionName = "2.0.0"
        longVersionCode = 99L
      },
    )
    val wrongPkgResult =
      GitHubUpdateRepository.verifyDownloadedApk(
        apkFile = wrongPkgApk,
        expectedPackageName = "lk.police.kegallecontacts",
        currentVersionCode = 6L,
        installedSigners = emptySet(),
        packageManager = context.packageManager,
        context = context,
      )
    assertTrue(wrongPkgResult is ApkDownloadAndVerifyResult.Failed)
    wrongPkgApk.delete()

    val downgradeApk =
      File(context.cacheDir, "downgrade.apk").apply { writeBytes(ByteArray(2048) { 2 }) }
    shadowPm.setPackageArchiveInfo(
      downgradeApk.absolutePath,
      PackageInfo().apply {
        packageName = "lk.police.kegallecontacts"
        versionName = "1.2.1"
        longVersionCode = 5L
      },
    )
    val downgradeResult =
      GitHubUpdateRepository.verifyDownloadedApk(
        apkFile = downgradeApk,
        expectedPackageName = "lk.police.kegallecontacts",
        currentVersionCode = 6L,
        installedSigners = emptySet(),
        packageManager = context.packageManager,
        context = context,
      )
    assertTrue(downgradeResult is ApkDownloadAndVerifyResult.Failed)
    downgradeApk.delete()

    val wrongSignerApk =
      File(context.cacheDir, "wrong-signer.apk").apply { writeBytes(ByteArray(2048) { 3 }) }
    shadowPm.setPackageArchiveInfo(
      wrongSignerApk.absolutePath,
      PackageInfo().apply {
        packageName = "lk.police.kegallecontacts"
        versionName = "1.4.0"
        longVersionCode = 7L
        signatures = arrayOf(Signature(ByteArray(32) { 0x11 }))
      },
    )
    val wrongSignerResult =
      GitHubUpdateRepository.verifyDownloadedApk(
        apkFile = wrongSignerApk,
        expectedPackageName = "lk.police.kegallecontacts",
        currentVersionCode = 6L,
        installedSigners = setOf("BE:27:51:D7:3D:80:9A:1B:9B:96:67:8E:79:91:CE:35:23:71:EF:38:EB:82:3B:FF:37:ED:50:54:F7:A2:C1:58"),
        packageManager = context.packageManager,
        context = context,
      )
    assertTrue(wrongSignerResult is ApkDownloadAndVerifyResult.Failed)
    wrongSignerApk.delete()
  }

  @Test
  fun `prefers signed kegalle release APK over unsigned APK when multiple assets exist`() {
    val json =
      """
      {
        "tag_name": "v1.3.0",
        "name": "Release 1.3.0",
        "assets": [
          {
            "name": "app-release-unsigned.apk",
            "browser_download_url": "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.3.0/app-release-unsigned.apk",
            "size": 9000000
          },
          {
            "name": "kegalle-police-contacts-v1.3.0.apk",
            "browser_download_url": "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.3.0/kegalle-police-contacts-v1.3.0.apk",
            "size": 11000000
          }
        ]
      }
      """.trimIndent()

    val info = GitHubUpdateRepository.parseLatestReleaseJson(json)
    assertNotNull(info)
    assertEquals("kegalle-police-contacts-v1.3.0.apk", info!!.apkFileName)
  }

  @Test
  fun `update prompt policy throttles resume checks and deduplicates dialog per tag`() {
    assertTrue(UpdatePromptPolicy.shouldRunThrottledCheck(0L, 1_000L))
    assertFalse(UpdatePromptPolicy.shouldRunThrottledCheck(1_000L, 30_000L))
    assertTrue(UpdatePromptPolicy.shouldRunThrottledCheck(1_000L, 61_000L))

    val prompted = setOf("v1.3.0")
    assertFalse(
      UpdatePromptPolicy.shouldAutoShowPrompt(
        promptedTags = prompted,
        tagName = "v1.3.0",
        isDialogCurrentlyVisible = false,
      )
    )
    assertFalse(
      UpdatePromptPolicy.shouldAutoShowPrompt(
        promptedTags = emptySet(),
        tagName = "v1.4.0",
        isDialogCurrentlyVisible = true,
      )
    )
    assertTrue(
      UpdatePromptPolicy.shouldAutoShowPrompt(
        promptedTags = prompted,
        tagName = "v1.4.0",
        isDialogCurrentlyVisible = false,
      )
    )
  }
}
