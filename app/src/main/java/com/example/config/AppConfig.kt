package com.example.config

import com.example.BuildConfig

object AppConfig {
  val firebaseApiKey: String = BuildConfig.FIREBASE_API_KEY.trim()
  val firebaseAppId: String = BuildConfig.FIREBASE_APP_ID.trim()
  val firebaseProjectId: String = BuildConfig.FIREBASE_PROJECT_ID.trim()
  val githubOwner: String = BuildConfig.GITHUB_OWNER.trim()
  val githubRepo: String = BuildConfig.GITHUB_REPO.trim()
  val googleWebClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
  val versionName: String = BuildConfig.VERSION_NAME
  val versionCode: Int = BuildConfig.VERSION_CODE
  val applicationId: String = BuildConfig.APPLICATION_ID

  fun missingFirebaseKeys(): List<String> {
    val missing = mutableListOf<String>()
    if (isPlaceholder(firebaseApiKey, "YOUR_FIREBASE_API_KEY")) missing.add("FIREBASE_API_KEY")
    if (isPlaceholder(firebaseAppId, "YOUR_FIREBASE_APP_ID")) missing.add("FIREBASE_APP_ID")
    if (isPlaceholder(firebaseProjectId, "YOUR_FIREBASE_PROJECT_ID")) {
      missing.add("FIREBASE_PROJECT_ID")
    }
    return missing
  }

  fun isFirebaseConfigured(): Boolean = missingFirebaseKeys().isEmpty()

  fun isGoogleSignInConfigured(): Boolean {
    return !isPlaceholder(googleWebClientId, "YOUR_GOOGLE_WEB_CLIENT_ID") &&
      googleWebClientId.contains(".apps.googleusercontent.com")
  }

  fun isGitHubConfigured(): Boolean {
    return !isPlaceholder(githubOwner, "YOUR_GITHUB_USERNAME") &&
      githubRepo.isNotBlank() &&
      !githubRepo.startsWith("YOUR_")
  }

  private fun isPlaceholder(value: String, expectedPlaceholder: String): Boolean {
    return value.isBlank() ||
      value == expectedPlaceholder ||
      value.startsWith("YOUR_") ||
      value.equals("null", ignoreCase = true)
  }
}
