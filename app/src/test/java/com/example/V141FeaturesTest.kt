package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.test.core.app.ApplicationProvider
import com.example.data.CachedUserProfile
import com.example.data.PackageInstallEvent
import com.example.data.PackageUpdateResultBus
import com.example.data.ProfileResolutionPolicy
import com.example.data.RemoteProfileFetchResult
import com.example.data.SharedPreferencesProfileCacheStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V141FeaturesTest {

  @Test
  fun `profile resolution policy prioritizes server remote found and refreshes local cache`() {
    val remote =
      RemoteProfileFetchResult.Found(
        displayName = "PC 12345 Saman",
        mobileNumber = "0712345678",
        directoryConsent = true,
        isFromCache = false,
      )
    val cached =
      CachedUserProfile(
        uid = "uid_1",
        displayName = "Old Name",
        mobileNumber = "0711111111",
        lastKnownDirectoryConsent = false,
        updatedAtMillis = 1000L,
      )

    val resolved =
      ProfileResolutionPolicy.resolve(
        remoteResult = remote,
        cachedProfile = cached,
        pendingDraft = null,
        fallbackName = "Fallback",
        fallbackPhone = "0710000000",
        promptDismissedForSession = false,
      )

    assertEquals("PC 12345 Saman", resolved.displayName)
    assertEquals("0712345678", resolved.mobileNumber)
    assertTrue(resolved.directoryConsent)
    assertFalse(resolved.needsMobilePrompt)
    assertFalse(resolved.isProfileOfflineCached)
    assertFalse(resolved.shouldBootstrapRemote)
    assertTrue(resolved.shouldRefreshLocalCache)
  }

  @Test
  fun `profile resolution policy falls back to cached profile on read failed and avoids overwriting or prompting`() {
    val failed = RemoteProfileFetchResult.ReadFailed("Network timeout")
    val cached =
      CachedUserProfile(
        uid = "uid_2",
        displayName = "Cached Officer",
        mobileNumber = "0719999999",
        lastKnownDirectoryConsent = true,
        updatedAtMillis = 1000L,
      )

    val resolved =
      ProfileResolutionPolicy.resolve(
        remoteResult = failed,
        cachedProfile = cached,
        pendingDraft = null,
        fallbackName = "Fallback",
        fallbackPhone = "0710000000",
        promptDismissedForSession = false,
      )

    assertEquals("Cached Officer", resolved.displayName)
    assertEquals("0719999999", resolved.mobileNumber)
    assertTrue(resolved.directoryConsent)
    assertFalse(resolved.needsMobilePrompt) // Never prompt mobile prompt on read failure
    assertTrue(resolved.isProfileOfflineCached)
    assertFalse(resolved.shouldBootstrapRemote)
    assertFalse(resolved.shouldRefreshLocalCache)
  }

  @Test
  fun `profile resolution policy bootstraps missing remote doc with consent false without overwriting cache`() {
    val missing = RemoteProfileFetchResult.ConfirmedMissing
    val cached =
      CachedUserProfile(
        uid = "uid_3",
        displayName = "Draft Name",
        mobileNumber = "0713333333",
        lastKnownDirectoryConsent = false,
        updatedAtMillis = 1000L,
      )

    val resolved =
      ProfileResolutionPolicy.resolve(
        remoteResult = missing,
        cachedProfile = cached,
        pendingDraft = null,
        fallbackName = "Fallback",
        fallbackPhone = "0710000000",
        promptDismissedForSession = false,
      )

    assertEquals("Draft Name", resolved.displayName)
    assertEquals("0713333333", resolved.mobileNumber)
    assertFalse(resolved.directoryConsent) // Never auto-publish into public directory
    assertTrue(resolved.shouldBootstrapRemote)
    assertFalse(resolved.shouldRefreshLocalCache)
  }

  @Test
  fun `shared preferences profile cache store saves and retrieves uid scoped profile without credentials`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SharedPreferencesProfileCacheStore(context)

    store.save(
      uid = "sec_uid_999",
      displayName = "Inspector Gunawardena",
      mobileNumber = "0715555555",
      lastKnownDirectoryConsent = true,
    )

    val retrieved = store.get("sec_uid_999")
    assertNotNull(retrieved)
    assertEquals("sec_uid_999", retrieved!!.uid)
    assertEquals("Inspector Gunawardena", retrieved.displayName)
    assertEquals("0715555555", retrieved.mobileNumber)
    assertTrue(retrieved.lastKnownDirectoryConsent)

    // Isolation check: different UID returns null
    assertNull(store.get("other_uid_888"))
  }

  @Test
  fun `package update result bus parses status intent correctly`() {
    val intent =
      Intent().apply {
        putExtra(PackageInstaller.EXTRA_SESSION_ID, 42)
        putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_SUCCESS)
      }

    val event = PackageUpdateResultBus.parseIntentToEvent(intent)
    assertTrue(event is PackageInstallEvent.Succeeded)
    assertEquals(42, (event as PackageInstallEvent.Succeeded).sessionId)

    val failedIntent =
      Intent().apply {
        putExtra(PackageInstaller.EXTRA_SESSION_ID, 101)
        putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_ABORTED)
        putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, "User aborted")
      }
    val cancelEvent = PackageUpdateResultBus.parseIntentToEvent(failedIntent)
    assertTrue(cancelEvent is PackageInstallEvent.Cancelled)
  }
}
