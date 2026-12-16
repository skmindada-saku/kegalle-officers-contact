package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.config.AppConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import kotlinx.coroutines.CancellationException

sealed interface GoogleCredentialFetchResult {
  data class Token(val idToken: String) : GoogleCredentialFetchResult

  data object Cancelled : GoogleCredentialFetchResult

  data class Failed(val message: String) : GoogleCredentialFetchResult
}

object GoogleSignInHelper {
  private const val TAG = "GoogleSignInHelper"

  private tailrec fun Context?.findActivity(): Activity? =
    when (this) {
      is Activity -> this
      is ContextWrapper -> baseContext.findActivity()
      else -> null
    }

  suspend fun requestInteractiveGoogleIdToken(context: Context): GoogleCredentialFetchResult {
    if (!AppConfig.isGoogleSignInConfigured()) {
      return GoogleCredentialFetchResult.Failed(
        "Google Sign-In සැකසීම සම්පූර්ණ නැත (GOOGLE_WEB_CLIENT_ID අවශ්‍ය වේ). " +
          "GOOGLE_SIGNIN_SETUP_SI.md උපදෙස් අනුව Web Client ID සකසන්න."
      )
    }

    val activity =
      context.findActivity()
        ?: return GoogleCredentialFetchResult.Failed(
          "Google පිවිසුම ආරම්භ කිරීමට Activity සන්දර්භය හමු නොවීය."
        )

    val credentialManager = CredentialManager.create(activity)
    val signInOption =
      GetSignInWithGoogleOption.Builder(serverClientId = AppConfig.googleWebClientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    return try {
      val response = credentialManager.getCredential(activity, request)
      val cred = response.credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        if (token.isNotBlank()) {
          GoogleCredentialFetchResult.Token(token)
        } else {
          GoogleCredentialFetchResult.Failed("Google ID Token හිස් විය.")
        }
      } else {
        GoogleCredentialFetchResult.Failed("අනපේක්ෂිත Google Credential වර්ගයකි.")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
      GoogleCredentialFetchResult.Cancelled
    } catch (e: CancellationException) {
      throw e
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google credential available on device: ${e.message}", e)
      GoogleCredentialFetchResult.Failed(
        "මෙම උපාංගයේ Google ගිණුමක් සොයාගත නොහැකි විය හෝ SHA-1/Web Client ID සැකසීම පරීක්ෂා කළ යුතුය."
      )
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Credential Manager error during Google Sign-In", e)
      GoogleCredentialFetchResult.Failed(
        "Google පිවිසුමේ දෝෂයක්: ${e.localizedMessage ?: "නොදන්නා දෝෂයකි"}"
      )
    } catch (e: Exception) {
      Log.e(TAG, "Unexpected Google Sign-In failure", e)
      GoogleCredentialFetchResult.Failed(
        "Google පිවිසුම අසාර්ථක විය: ${e.localizedMessage ?: "නොදන්නා දෝෂයකි"}"
      )
    }
  }

  suspend fun attemptSilentGoogleIdToken(context: Context): String? {
    if (!AppConfig.isGoogleSignInConfigured()) return null
    val activity = context.findActivity() ?: return null
    val credentialManager = CredentialManager.create(activity)
    val googleIdOption =
      GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(AppConfig.googleWebClientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()

    return try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        GoogleIdTokenCredential.createFrom(cred.data).idToken.takeIf { it.isNotBlank() }
      } else {
        null
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      null
    }
  }

  suspend fun clearCredentialStateSafely(context: Context) {
    try {
      CredentialManager.create(context.applicationContext)
        .clearCredentialState(ClearCredentialStateRequest())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Failed to clear Credential Manager state: ${e.message}")
    }
  }
}
