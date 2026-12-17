package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.config.AppConfig
import com.example.config.FirebaseBackendState
import com.example.config.FirebaseClientProvider
import com.example.csv.CsvParseResult
import com.example.csv.OfficerCsvParser
import com.example.data.ContactsRepository
import com.example.model.OfficerContact
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseConfigAndManifestTest {

  @Test
  fun `applicationId and version match required identity`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("lk.police.kegallecontacts", BuildConfig.APPLICATION_ID)
    assertEquals("1.4.1", BuildConfig.VERSION_NAME)
    assertEquals(8, BuildConfig.VERSION_CODE)
    assertEquals(37, context.applicationInfo.targetSdkVersion)
    assertEquals(24, context.applicationInfo.minSdkVersion)
    assertEquals("skmindada-saku", AppConfig.githubOwner)
    assertEquals("kegalle-officers-contact", AppConfig.githubRepo)
  }

  @Test
  fun `firebase initialization handles placeholder config safely without crashing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val state = FirebaseClientProvider.getOrInitialize(context)
    if (AppConfig.isFirebaseConfigured()) {
      assertTrue(state is FirebaseBackendState.Ready)
    } else {
      assertTrue(state is FirebaseBackendState.SetupRequired)
      val setup = state as FirebaseBackendState.SetupRequired
      assertTrue(setup.missingKeys.isNotEmpty())
    }
  }

  @Test
  fun `firebase options initialize cleanly without google-services json`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val testAppName = "synthetic_test_app"
    val existing = FirebaseApp.getApps(context).firstOrNull { it.name == testAppName }
    val app =
      existing
        ?: FirebaseApp.initializeApp(
          context,
          FirebaseOptions.Builder()
            .setApiKey("AIzaSySyntheticTestKeyForUnitVerification00")
            .setApplicationId("1:123456789000:android:0011223344556677")
            .setProjectId("synthetic-kegalle-test")
            .build(),
          testAppName,
        )
    assertEquals("synthetic-kegalle-test", app.options.projectId)
    assertFalse(app.options.apiKey.isBlank())
    app.delete()
  }

  @Test
  fun `synthetic CSV fixture parses strictly two fields and ignores extra columns`() {
    val syntheticFile =
      listOf(
          File("synthetic-test-data/synthetic_contacts_test.csv"),
          File("../synthetic-test-data/synthetic_contacts_test.csv"),
        )
        .firstOrNull { it.exists() }

    assertTrue("Synthetic test CSV fixture must exist", syntheticFile != null && syntheticFile.exists())
    val parsed = syntheticFile!!.inputStream().use { OfficerCsvParser.parse(it) }
    assertTrue(parsed is CsvParseResult.Success)
    val summary = (parsed as CsvParseResult.Success).summary

    assertEquals(5, summary.totalRows)
    assertEquals(5, summary.validRecords.size)
    assertEquals(1, summary.missingMobileCount)
    assertEquals(0, summary.missingNameCount)
    assertEquals(
      listOf("ID", "NIC Number", "Branch", "Duty Detail", "Status"),
      summary.ignoredExtraColumns,
    )

    val plan = ContactsRepository.prepareImportPlan(summary.validRecords, emptyList())
    assertEquals(1, plan.batches.size)
    plan.batches.flatten().forEach { payload ->
      val contact = OfficerContact(id = payload.docId, displayName = payload.displayName, mobileNumber = payload.mobileNumber)
      assertEquals(setOf("displayName", "mobileNumber"), contact.toFirestoreMap().keys)
    }
  }
}
