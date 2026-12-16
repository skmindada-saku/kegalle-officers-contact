package com.example.config

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

sealed interface FirebaseBackendState {
  data class Ready(
    val app: FirebaseApp,
    val auth: FirebaseAuth,
    val firestore: FirebaseFirestore,
  ) : FirebaseBackendState

  data class SetupRequired(
    val missingKeys: List<String>,
    val errorDetail: String? = null,
  ) : FirebaseBackendState
}

object FirebaseClientProvider {
  private const val APP_NAME = "kegalle_police_contacts"

  @Volatile private var cachedState: FirebaseBackendState? = null

  fun getOrInitialize(context: Context): FirebaseBackendState {
    cachedState?.let { return it }
    synchronized(this) {
      cachedState?.let { return it }
      val missing = AppConfig.missingFirebaseKeys()
      if (missing.isNotEmpty()) {
        val state = FirebaseBackendState.SetupRequired(missingKeys = missing)
        cachedState = state
        return state
      }

      return try {
        val appContext = context.applicationContext
        val existingApp =
          FirebaseApp.getApps(appContext).firstOrNull { it.name == APP_NAME }
            ?: run {
              val options =
                FirebaseOptions.Builder()
                  .setApiKey(AppConfig.firebaseApiKey)
                  .setApplicationId(AppConfig.firebaseAppId)
                  .setProjectId(AppConfig.firebaseProjectId)
                  .build()
              FirebaseApp.initializeApp(appContext, options, APP_NAME)
            }

        val auth = FirebaseAuth.getInstance(existingApp)
        val firestore = FirebaseFirestore.getInstance(existingApp)
        firestore.firestoreSettings = firestoreSettings {
          setLocalCacheSettings(persistentCacheSettings {})
        }

        val state = FirebaseBackendState.Ready(app = existingApp, auth = auth, firestore = firestore)
        cachedState = state
        state
      } catch (e: Exception) {
        val state =
          FirebaseBackendState.SetupRequired(
            missingKeys = emptyList(),
            errorDetail = e.message ?: "Firebase initialization failed",
          )
        cachedState = state
        state
      }
    }
  }
}
