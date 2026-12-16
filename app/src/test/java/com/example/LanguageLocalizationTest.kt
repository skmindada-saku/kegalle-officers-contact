package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.config.AppLanguage
import com.example.config.LanguageManager
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.KegalleContactsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageLocalizationTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `default language is Sinhala and saving language preference persists`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context
      .getSharedPreferences(LanguageManager.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()

    assertEquals(AppLanguage.SINHALA, LanguageManager.getSavedLanguage(context))

    LanguageManager.saveLanguage(context, AppLanguage.ENGLISH)
    assertEquals(AppLanguage.ENGLISH, LanguageManager.getSavedLanguage(context))

    LanguageManager.saveLanguage(context, AppLanguage.SINHALA)
    assertEquals(AppLanguage.SINHALA, LanguageManager.getSavedLanguage(context))
  }

  @Test
  fun `every string resource exists in both Sinhala and English resource tables`() {
    val baseContext = ApplicationProvider.getApplicationContext<Context>()
    val siContext =
      baseContext.createConfigurationContext(
        LanguageManager.createLocalizedConfiguration(baseContext, AppLanguage.SINHALA)
      )
    val enContext =
      baseContext.createConfigurationContext(
        LanguageManager.createLocalizedConfiguration(baseContext, AppLanguage.ENGLISH)
      )

    val stringFields = R.string::class.java.fields
    assertTrue("Expected localized string resources", stringFields.size > 100)

    val nonIdenticalIgnored =
      setOf(
        "app_name",
        "language_sinhala",
        "language_english",
        "language_short_si",
        "language_short_en",
        "title_csv_import",
        "auth_brand_footer",
        "phone_otp_chip",
        "phone_otp_dialog_title",
        "provider_email",
        "provider_phone",
        "role_admin",
        "role_user",
        "stat_last_sync",
        "stat_sync_offline",
        "sort_az",
        "sort_za",
        "nav_csv_import",
        "nav_updates",
        "nav_admin",
        "sync_label",
      )

    for (field in stringFields) {
      val resId = field.getInt(null)
      val siVal = siContext.resources.getString(resId)
      val enVal = enContext.resources.getString(resId)
      assertTrue("Empty Sinhala string for ${field.name}", siVal.isNotBlank())
      assertTrue("Empty English string for ${field.name}", enVal.isNotBlank())
      if (field.name !in nonIdenticalIgnored) {
        assertNotEquals("Expected localized translation for ${field.name}", siVal, enVal)
      }
    }
  }

  @Test
  fun `runtime language change updates Compose UI text immediately without restart`() {
    val baseContext = ApplicationProvider.getApplicationContext<Context>()
    var activeLanguage by mutableStateOf(AppLanguage.SINHALA)

    composeTestRule.setContent {
      val wrapped = LanguageManager.wrapActivityContext(baseContext, activeLanguage)
      CompositionLocalProvider(
        LocalContext provides wrapped,
        LocalConfiguration provides wrapped.resources.configuration,
      ) {
        KegalleContactsTheme {
          LoginScreen(
            isOnline = true,
            isLoading = false,
            bannerMessage = null,
            authFeedback = null,
            currentLanguage = activeLanguage,
            onToggleLanguage = {
              activeLanguage =
                if (activeLanguage == AppLanguage.SINHALA) AppLanguage.ENGLISH
                else AppLanguage.SINHALA
            },
            onSignInWithEmail = { _, _ -> },
            onContinueWithGoogle = {},
            onNavigateToRegister = {},
            onSendPasswordReset = {},
            onClearFeedback = {},
            onCheckUpdates = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("නිලධාරී පිවිසුම").assertIsDisplayed()

    composeTestRule.onNodeWithTag("language_toggle_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Officer Sign In").assertIsDisplayed()
  }
}
