package com.example

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.config.SeasonalThemePolicy
import com.example.data.GitHubReleaseInfo
import com.example.data.UpdateCheckResult
import com.example.model.CloudSyncStatus
import com.example.model.ContactsUiState
import com.example.model.OfficerContact
import com.example.model.UserRole
import com.example.model.resolveCloudSyncStatus
import com.example.ui.components.FestiveSnowfallOverlay
import com.example.ui.screens.ContactsDirectoryScreen
import com.example.ui.screens.UpdateDialog
import com.example.ui.theme.FestiveUiState
import com.example.ui.theme.KegalleContactsTheme
import com.example.ui.theme.LocalFestiveUiState
import com.example.ui.viewmodel.UpdateDialogUiState
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V14FeaturesTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `seasonal festive theme runs through Jan 10 2027 and stops automatically on Jan 11 2027`() {
    assertTrue(SeasonalThemePolicy.isFestiveSeasonActive(2026, 12, 1))
    assertTrue(SeasonalThemePolicy.isFestiveSeasonActive(2026, 12, 16))
    assertTrue(SeasonalThemePolicy.isFestiveSeasonActive(2026, 12, 25))
    assertTrue(SeasonalThemePolicy.isFestiveSeasonActive(2027, 1, 1))
    assertTrue(SeasonalThemePolicy.isFestiveSeasonActive(2027, 1, 10))

    assertFalse(SeasonalThemePolicy.isFestiveSeasonActive(2027, 1, 11))
    assertFalse(SeasonalThemePolicy.isFestiveSeasonActive(2027, 1, 31))
    assertFalse(SeasonalThemePolicy.isFestiveSeasonActive(2027, 2, 1))
    assertFalse(SeasonalThemePolicy.isFestiveSeasonActive(2026, 11, 30))

    val calendarJan10 =
      Calendar.getInstance().apply {
        set(2027, Calendar.JANUARY, 10, 23, 59, 0)
      }
    assertTrue(SeasonalThemePolicy.isFestiveSeasonActive(calendarJan10))

    val calendarJan11 =
      Calendar.getInstance().apply {
        set(2027, Calendar.JANUARY, 11, 0, 1, 0)
      }
    assertFalse(SeasonalThemePolicy.isFestiveSeasonActive(calendarJan11))
  }

  @Test
  fun `festive animations pause when Battery Saver or reduced motion is enabled`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val shadowPower = Shadows.shadowOf(powerManager)

    shadowPower.setIsPowerSaveMode(false)
    Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    assertTrue(SeasonalThemePolicy.shouldAnimateFestiveEffects(context, isFestive = true))

    shadowPower.setIsPowerSaveMode(true)
    assertFalse(SeasonalThemePolicy.shouldAnimateFestiveEffects(context, isFestive = true))

    shadowPower.setIsPowerSaveMode(false)
    Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    assertFalse(SeasonalThemePolicy.shouldAnimateFestiveEffects(context, isFestive = true))

    Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    assertFalse(SeasonalThemePolicy.shouldAnimateFestiveEffects(context, isFestive = false))
  }

  @Test
  fun `festive snowfall overlay respects reduced motion and off-season state`() {
    var animate by mutableStateOf(true)
    var enabled by mutableStateOf(true)

    composeTestRule.setContent {
      KegalleContactsTheme {
        FestiveSnowfallOverlay(enabled = enabled, animate = animate)
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("festive_snowfall_animated").assertExists()

    animate = false
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("festive_snowfall_static").assertExists()
    composeTestRule.onNodeWithTag("festive_snowfall_animated").assertDoesNotExist()

    enabled = false
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("festive_snowfall_static").assertDoesNotExist()
  }

  @Test
  fun `resolveCloudSyncStatus never claims SYNCED for cached, offline, pending, or errored data`() {
    assertEquals(
      CloudSyncStatus.SYNCED,
      resolveCloudSyncStatus(isOnline = true, isFromCache = false, hasPendingWrites = false, hasSyncError = false),
    )
    assertEquals(
      CloudSyncStatus.SYNCING,
      resolveCloudSyncStatus(isOnline = true, isFromCache = true, hasPendingWrites = false, hasSyncError = false),
    )
    assertEquals(
      CloudSyncStatus.PENDING_WRITES,
      resolveCloudSyncStatus(isOnline = true, isFromCache = false, hasPendingWrites = true, hasSyncError = false),
    )
    assertEquals(
      CloudSyncStatus.OFFLINE_CACHE,
      resolveCloudSyncStatus(isOnline = false, isFromCache = true, hasPendingWrites = false, hasSyncError = false),
    )
    assertEquals(
      CloudSyncStatus.ERROR,
      resolveCloudSyncStatus(isOnline = true, isFromCache = false, hasPendingWrites = false, hasSyncError = true),
    )

    val cachedState =
      ContactsUiState.Ready(
        contacts = emptyList(),
        syncStatus = CloudSyncStatus.SYNCED,
        isFromCache = true,
        hasPendingWrites = false,
        isOnline = true,
      )
    assertFalse(cachedState.isServerConfirmedSync)
  }

  @Test
  fun `main screen hides summary cards cleanly and moves them into More menu without false Synced on cache`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val contacts =
      listOf(
        OfficerContact(id = "c1", displayName = "IP 1001 Saman", mobileNumber = "0710000001"),
        OfficerContact(id = "c2", displayName = "PC 2002 Perera", mobileNumber = ""),
      )
    val cachedState =
      ContactsUiState.Ready(
        contacts = contacts,
        syncStatus = CloudSyncStatus.SYNCING,
        isFromCache = true,
        hasPendingWrites = false,
        isOnline = true,
        lastSuccessfulSyncMillis = 1_765_900_000_000L,
      )

    composeTestRule.setContent {
      KegalleContactsTheme {
        ContactsDirectoryScreen(
          userEmail = "officer@kegalle.police.lk",
          userDisplayName = "Officer Test",
          userRole = UserRole.USER,
          contactsState = cachedState,
          filteredContacts = contacts,
          searchQuery = "",
          actionMessage = null,
          availableUpdateBanner = null,
          onSearchQueryChange = {},
          onAddContactClick = {},
          onEditContactClick = {},
          onOpenCsvImport = {},
          onCheckUpdates = {},
          onLogout = {},
          onClearActionMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_cloud_sync_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_cloud_sync_timestamp", useUnmergedTree = true).assertIsDisplayed()

    // Main screen must not show the old summary cards or false "Everything is Synced"
    val syncedText = context.getString(R.string.sync_synced_title)
    assertTrue(composeTestRule.onAllNodesWithText(syncedText).fetchSemanticsNodes().isEmpty())
    assertTrue(
      composeTestRule.onAllNodesWithText(context.getString(R.string.stat_all_contacts)).fetchSemanticsNodes().isEmpty()
    )

    // Open More menu -> summary section, stats dialog button, missing-phone filter, and Update check must appear
    composeTestRule.onNodeWithTag("more_options_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("more_menu_summary_section").assertIsDisplayed()
    composeTestRule.onNodeWithTag("more_sync_stats_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("more_filter_missing_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("more_update_check_menu_button").assertIsDisplayed()

    // Cached data must STILL never show "Everything is Synced" inside the More menu
    assertTrue(composeTestRule.onAllNodesWithText(syncedText, substring = true).fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun `live cloud sync header renders Connected, Offline, and Sync Failed honestly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val contacts = listOf(OfficerContact(id = "c1", displayName = "IP Saman", mobileNumber = "0711111111"))
    var currentState by
      mutableStateOf(
        ContactsUiState.Ready(
          contacts = contacts,
          syncStatus = CloudSyncStatus.SYNCED,
          isFromCache = false,
          hasPendingWrites = false,
          isOnline = true,
          lastSuccessfulSyncMillis = 1_765_900_000_000L,
        )
      )

    composeTestRule.setContent {
      KegalleContactsTheme {
        ContactsDirectoryScreen(
          userEmail = "admin@kegalle.police.lk",
          userDisplayName = "Admin",
          userRole = UserRole.ADMIN,
          contactsState = currentState,
          filteredContacts = contacts,
          searchQuery = "",
          actionMessage = null,
          availableUpdateBanner = null,
          onSearchQueryChange = {},
          onAddContactClick = {},
          onEditContactClick = {},
          onOpenCsvImport = {},
          onCheckUpdates = {},
          onLogout = {},
          onClearActionMessage = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText(context.getString(R.string.status_sync_connected)).assertIsDisplayed()

    currentState =
      currentState.copy(
        syncStatus = CloudSyncStatus.OFFLINE_CACHE,
        isFromCache = true,
        isOnline = false,
      )
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithText(
        "${context.getString(R.string.sync_offline)} • ${context.getString(R.string.sync_source_cache_short)}"
      )
      .assertIsDisplayed()

    currentState =
      currentState.copy(
        syncStatus = CloudSyncStatus.ERROR,
        errorBanner = "Transient network interruption",
      )
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText(context.getString(R.string.sync_failed)).assertIsDisplayed()
  }

  @Test
  fun `startup update dialog shows installed version, latest version, release notes, and dismisses cleanly`() {
    var dismissed = false
    val release =
      GitHubReleaseInfo(
        tagName = "v1.5.0",
        versionName = "1.5.0",
        releaseTitle = "Kegalle Police Contacts v1.5.0",
        releaseNotes = "- Security & festive improvements",
        apkDownloadUrl = "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.5.0/app.apk",
        apkFileName = "kegalle-police-contacts-v1.5.0.apk",
        apkSizeBytes = 12_345_678L,
        sha256DownloadUrl = "https://github.com/skmindada-saku/kegalle-officers-contact/releases/download/v1.5.0/app.apk.sha256",
      )

    composeTestRule.setContent {
      KegalleContactsTheme {
        UpdateDialog(
          state =
            UpdateDialogUiState(
              isVisible = true,
              isChecking = false,
              checkResult = UpdateCheckResult.UpdateAvailable(release),
            ),
          onDismiss = { dismissed = true },
          onDownload = {},
          canInstallPackages = { true },
          onOpenUnknownSources = {},
          onInstallVerifiedApk = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("update_installed_version").assertIsDisplayed()
    composeTestRule.onNodeWithTag("update_latest_version").assertIsDisplayed()
    composeTestRule.onNodeWithTag("update_release_notes").assertIsDisplayed()
    composeTestRule.onNodeWithTag("download_update_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("update_not_now_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("update_not_now_button").performClick()
    assertTrue(dismissed)
  }

  @Test
  fun `seasonal adaptive, monochrome vector, and normal fallback icon resources resolve cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher))
    assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round))
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_monochrome))
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_background))
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground))
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_background_standard))
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground_standard))
  }

  @Test
  fun `festive greeting pill hides automatically when festive mode is off`() {
    var festiveState by mutableStateOf(FestiveUiState(isFestive = true, animateEffects = false))

    composeTestRule.setContent {
      KegalleContactsTheme {
        CompositionLocalProvider(LocalFestiveUiState provides festiveState) {
          ContactsDirectoryScreen(
            userEmail = "officer@kegalle.police.lk",
            userDisplayName = "Officer",
            userRole = UserRole.USER,
            contactsState =
              ContactsUiState.Ready(
                contacts = emptyList(),
                syncStatus = CloudSyncStatus.SYNCED,
                isFromCache = false,
                hasPendingWrites = false,
                isOnline = true,
              ),
            filteredContacts = emptyList(),
            searchQuery = "",
            actionMessage = null,
            availableUpdateBanner = null,
            onSearchQueryChange = {},
            onAddContactClick = {},
            onEditContactClick = {},
            onOpenCsvImport = {},
            onCheckUpdates = {},
            onLogout = {},
            onClearActionMessage = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("festive_2027_badge").assertIsDisplayed()

    festiveState = FestiveUiState(isFestive = false, animateEffects = false)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("festive_2027_badge").assertDoesNotExist()
  }
}
