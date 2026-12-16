package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.config.AppConfig
import com.example.model.AuthProviderType
import com.example.model.CloudSyncStatus
import com.example.model.ContactsUiState
import com.example.model.OfficerContact
import com.example.model.UserRole
import com.example.ui.screens.ContactsDirectoryScreen
import com.example.ui.screens.EmailVerificationScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProfileDialog
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SetupRequiredScreen
import com.example.ui.theme.KegalleContactsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `app metadata matches Kegalle Police v1_2_1 specification`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Kegalle Contacts", context.getString(R.string.app_name))
    assertEquals("lk.police.kegallecontacts", AppConfig.applicationId)
    assertEquals("1.2.1", AppConfig.versionName)
    assertEquals(5, AppConfig.versionCode)
  }

  @Test
  fun `setup required screen renders safely when Firebase placeholders are active`() {
    composeTestRule.setContent {
      KegalleContactsTheme {
        SetupRequiredScreen(
          missingKeys = listOf("FIREBASE_API_KEY", "FIREBASE_APP_ID", "FIREBASE_PROJECT_ID"),
          detail = null,
          onCheckUpdates = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("setup_required_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("FIREBASE_API_KEY").assertIsDisplayed()
  }

  @Test
  fun `admin directory exposes add, edit, and CSV controls while keeping zero delete UI`() {
    val contacts =
      listOf(
        OfficerContact(id = "c1", displayName = "IP 1001 කේ.පී. සමන්", mobileNumber = "0710000001"),
        OfficerContact(id = "c2", displayName = "PC 2002 A. Perera", mobileNumber = ""),
      )

    composeTestRule.setContent {
      KegalleContactsTheme {
        ContactsDirectoryScreen(
          userEmail = "admin@kegalle.police.lk",
          userDisplayName = "Admin Officer",
          userRole = UserRole.ADMIN,
          contactsState =
            ContactsUiState.Ready(
              contacts = contacts,
              syncStatus = CloudSyncStatus.SYNCED,
              isFromCache = false,
              hasPendingWrites = false,
              isOnline = true,
            ),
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
    composeTestRule.onNodeWithText("ADMIN").assertIsDisplayed()
    composeTestRule.onNodeWithTag("contact_card_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("call_button_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("message_button_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("edit_button_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_contact_fab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("csv_import_menu_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_input").performTextInput("සමන්")

    // Verify no delete button or text exists anywhere in the UI
    assertFalse(
      composeTestRule.onNodeWithText("Delete", ignoreCase = true).let {
        try {
          it.assertExists()
          true
        } catch (_: AssertionError) {
          false
        }
      }
    )
  }

  @Test
  fun `normal USER directory hides add FAB, edit icons, and CSV import tab`() {
    val contacts =
      listOf(
        OfficerContact(id = "c1", displayName = "IP 1001 කේ.පී. සමන්", mobileNumber = "0710000001")
      )

    composeTestRule.setContent {
      KegalleContactsTheme {
        ContactsDirectoryScreen(
          userEmail = "user@kegalle.police.lk",
          userDisplayName = "Normal User",
          userRole = UserRole.USER,
          needsMobilePrompt = true,
          contactsState =
            ContactsUiState.Ready(
              contacts = contacts,
              syncStatus = CloudSyncStatus.SYNCED,
              isFromCache = false,
              hasPendingWrites = false,
              isOnline = true,
            ),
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
    composeTestRule.onNodeWithText("USER").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_nav_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("contacts_list").performScrollToNode(hasTestTag("complete_profile_banner"))
    composeTestRule.onNodeWithTag("complete_profile_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("contacts_list").performScrollToNode(hasTestTag("contact_card_c1"))
    composeTestRule.onNodeWithTag("contact_card_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("call_button_c1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("message_button_c1").assertIsDisplayed()

    composeTestRule.onNodeWithTag("add_contact_fab").assertDoesNotExist()
    composeTestRule.onNodeWithTag("edit_button_c1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("csv_import_menu_button").assertDoesNotExist()
  }

  @Test
  fun `login screen renders Google Sign-In, Email login, Forgot Password, and Create Account`() {
    composeTestRule.setContent {
      KegalleContactsTheme {
        LoginScreen(
          isOnline = true,
          isLoading = false,
          bannerMessage = null,
          authFeedback = null,
          onSignInWithEmail = { _, _ -> },
          onContinueWithGoogle = {},
          onNavigateToRegister = {},
          onSendPasswordReset = {},
          onClearFeedback = {},
          onCheckUpdates = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("animated_3d_logo").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_toggle_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_signin_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_email_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_password_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("forgot_password_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_account_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_email_input").performTextInput("officer@kegalle.lk")
  }

  @Test
  fun `register screen validates missing fields before calling backend`() {
    var registeredCalled = false
    composeTestRule.setContent {
      KegalleContactsTheme {
        RegisterScreen(
          isOnline = true,
          isLoading = false,
          serverError = null,
          onClearError = {},
          onRegister = { _, _, _, _, _ -> registeredCalled = true },
          onBackToLogin = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("register_submit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse(registeredCalled)
    composeTestRule.onNodeWithTag("register_error_banner").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `email verification and profile screens display required actions`() {
    composeTestRule.setContent {
      KegalleContactsTheme {
        EmailVerificationScreen(
          email = "test@kegalle.lk",
          displayName = "PC Test",
          statusMessage = "Verification link sent",
          isError = false,
          isBusy = false,
          onCheckVerified = {},
          onResendEmail = {},
          onSignOut = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("email_verification_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("check_verified_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("resend_verification_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("verification_signout_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `profile dialog renders role badge and editable fields`() {
    composeTestRule.setContent {
      KegalleContactsTheme {
        ProfileDialog(
          uid = "uid_12345",
          email = "officer@kegalle.lk",
          displayName = "PC 12345 Saman",
          mobileNumber = "0710000001",
          role = UserRole.USER,
          providerType = AuthProviderType.GOOGLE,
          isSaving = false,
          feedback = null,
          onDismiss = {},
          onSave = { _, _ -> },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("profile_role_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_name_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_mobile_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_save_button").assertIsDisplayed()
  }
}
