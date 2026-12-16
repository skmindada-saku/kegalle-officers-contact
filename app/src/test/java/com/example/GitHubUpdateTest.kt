package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ApkDownloadAndVerifyResult
import com.example.data.GitHubUpdateRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GitHubUpdateTest {

  @Test
  fun `parses GitHub latest release JSON with APK asset`() {
    val json =
      """
      {
        "tag_name": "v1.1.2",
        "name": "Release 1.1.2",
        "body": "Bug fixes and faster sync",
        "assets": [
          {
            "name": "kegalle-police-contacts-v1.1.2.apk",
            "browser_download_url": "https://github.com/example/kegalle-officers-contact/releases/download/v1.1.2/kegalle-police-contacts-v1.1.2.apk",
            "size": 10485760
          }
        ]
      }
      """.trimIndent()

    val info = GitHubUpdateRepository.parseLatestReleaseJson(json)
    assertNotNull(info)
    assertEquals("1.1.2", info!!.versionName)
    assertEquals("v1.1.2", info.tagName)
    assertEquals("Bug fixes and faster sync", info.releaseNotes)
    assertEquals("kegalle-police-contacts-v1.1.2.apk", info.apkFileName)
    assertEquals(10485760L, info.apkSizeBytes)
  }

  @Test
  fun `semantic version comparison detects update, same version, and downgrade`() {
    assertTrue(GitHubUpdateRepository.compareSemanticVersions("1.1.2", "1.1.1") > 0)
    assertTrue(GitHubUpdateRepository.compareSemanticVersions("1.2.0", "1.1.9") > 0)
    assertEquals(0, GitHubUpdateRepository.compareSemanticVersions("1.1.1", "v1.1.1"))
    assertTrue(GitHubUpdateRepository.compareSemanticVersions("1.1.0", "1.1.1") < 0)
  }

  @Test
  fun `invalid or empty APK file is rejected`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tempFile = File(context.cacheDir, "invalid-test.apk").apply { writeText("not-an-apk") }

    val result =
      GitHubUpdateRepository.verifyDownloadedApk(
        apkFile = tempFile,
        expectedPackageName = "lk.police.kegallecontacts",
        currentVersionCode = 3L,
        installedSigners = emptySet(),
        packageManager = context.packageManager,
      )
    tempFile.delete()
    assertTrue(result is ApkDownloadAndVerifyResult.Failed)
  }

  @Test
  fun `prefers signed kegalle release APK over unsigned APK when multiple assets exist`() {
    val json =
      """
      {
        "tag_name": "v1.1.3",
        "name": "Release 1.1.3",
        "assets": [
          {
            "name": "app-release-unsigned.apk",
            "browser_download_url": "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.1.3/app-release-unsigned.apk",
            "size": 9000000
          },
          {
            "name": "kegalle-police-contacts-v1.1.3.apk",
            "browser_download_url": "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.1.3/kegalle-police-contacts-v1.1.3.apk",
            "size": 11000000
          }
        ]
      }
      """.trimIndent()

    val info = GitHubUpdateRepository.parseLatestReleaseJson(json)
    assertNotNull(info)
    assertEquals("kegalle-police-contacts-v1.1.3.apk", info!!.apkFileName)
  }
}
