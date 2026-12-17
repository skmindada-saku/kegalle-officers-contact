package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Non-sensitive UID-scoped local profile continuity cache.
 * Stores ONLY display name, mobile number, last-known directory consent, and cache timestamp.
 * Never stores passwords, tokens, keys, or authentication credentials.
 */
data class CachedUserProfile(
  val uid: String,
  val displayName: String,
  val mobileNumber: String,
  val lastKnownDirectoryConsent: Boolean,
  val updatedAtMillis: Long,
)

sealed interface RemoteProfileFetchResult {
  data class Found(
    val displayName: String,
    val mobileNumber: String,
    val directoryConsent: Boolean,
    val isFromCache: Boolean = false,
  ) : RemoteProfileFetchResult

  data object ConfirmedMissing : RemoteProfileFetchResult

  data class ReadFailed(val reason: String? = null) : RemoteProfileFetchResult
}

data class ResolvedProfileSessionState(
  val displayName: String,
  val mobileNumber: String,
  val directoryConsent: Boolean,
  val needsMobilePrompt: Boolean,
  val isProfileOfflineCached: Boolean,
  val shouldBootstrapRemote: Boolean,
  val shouldRefreshLocalCache: Boolean,
)

interface ProfileCacheStore {
  fun get(uid: String): CachedUserProfile?

  fun save(
    uid: String,
    displayName: String,
    mobileNumber: String,
    lastKnownDirectoryConsent: Boolean,
    updatedAtMillis: Long = System.currentTimeMillis(),
  )
}

class SharedPreferencesProfileCacheStore(context: Context) : ProfileCacheStore {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  override fun get(uid: String): CachedUserProfile? {
    val cleanUid = uid.trim()
    if (cleanUid.isEmpty()) return null
    val keyPrefix = keyPrefixFor(cleanUid)
    if (!prefs.contains("${keyPrefix}updated_at")) return null

    val name = prefs.getString("${keyPrefix}name", "").orEmpty().trim()
    val mobile = prefs.getString("${keyPrefix}mobile", "").orEmpty().trim()
    val consent = prefs.getBoolean("${keyPrefix}consent", false)
    val updatedAt = prefs.getLong("${keyPrefix}updated_at", 0L)
    return CachedUserProfile(
      uid = cleanUid,
      displayName = name,
      mobileNumber = mobile,
      lastKnownDirectoryConsent = consent,
      updatedAtMillis = updatedAt,
    )
  }

  override fun save(
    uid: String,
    displayName: String,
    mobileNumber: String,
    lastKnownDirectoryConsent: Boolean,
    updatedAtMillis: Long,
  ) {
    val cleanUid = uid.trim()
    if (cleanUid.isEmpty()) return
    val keyPrefix = keyPrefixFor(cleanUid)
    prefs
      .edit()
      .putString("${keyPrefix}name", displayName.trim())
      .putString("${keyPrefix}mobile", mobileNumber.trim())
      .putBoolean("${keyPrefix}consent", lastKnownDirectoryConsent)
      .putLong("${keyPrefix}updated_at", updatedAtMillis)
      .apply()
  }

  private fun keyPrefixFor(uid: String): String = "profile_${uid}_"

  companion object {
    const val PREFS_NAME = "kegalle_uid_profile_cache"
  }
}

object ProfileResolutionPolicy {
  fun resolve(
    remoteResult: RemoteProfileFetchResult,
    cachedProfile: CachedUserProfile?,
    pendingDraft: Pair<String, String>?,
    fallbackName: String,
    fallbackPhone: String,
    promptDismissedForSession: Boolean,
  ): ResolvedProfileSessionState {
    val draftName = pendingDraft?.first?.trim()?.takeIf { it.isNotBlank() }
    val draftMobile = pendingDraft?.second?.trim()?.takeIf { it.isNotBlank() }
    val cachedName = cachedProfile?.displayName?.trim()?.takeIf { it.isNotBlank() }
    val cachedMobile = cachedProfile?.mobileNumber?.trim()?.takeIf { it.isNotBlank() }

    return when (remoteResult) {
      is RemoteProfileFetchResult.Found -> {
        if (!remoteResult.isFromCache) {
          // Server-confirmed remote document is the source of truth and refreshes local cache.
          val resolvedName =
            remoteResult.displayName.trim().ifBlank {
              draftName ?: cachedName ?: fallbackName
            }
          val resolvedMobile = remoteResult.mobileNumber.trim().ifBlank { draftMobile.orEmpty() }
          val resolvedConsent = remoteResult.directoryConsent
          val mobileAbsentAfterChecks =
            resolvedMobile.isBlank() && !promptDismissedForSession
          ResolvedProfileSessionState(
            displayName = resolvedName,
            mobileNumber = resolvedMobile,
            directoryConsent = resolvedConsent,
            needsMobilePrompt = mobileAbsentAfterChecks,
            isProfileOfflineCached = false,
            shouldBootstrapRemote = false,
            shouldRefreshLocalCache = true,
          )
        } else {
          // Firestore offline cache hit: prefer non-blank remote cache or UID local cache; never prompt blindly offline.
          val resolvedName =
            remoteResult.displayName.trim().ifBlank {
              draftName ?: cachedName ?: fallbackName
            }
          val resolvedMobile =
            remoteResult.mobileNumber.trim().ifBlank {
              draftMobile ?: cachedMobile.orEmpty()
            }
          val resolvedConsent =
            cachedProfile?.lastKnownDirectoryConsent ?: remoteResult.directoryConsent
          ResolvedProfileSessionState(
            displayName = resolvedName,
            mobileNumber = resolvedMobile,
            directoryConsent = resolvedConsent,
            needsMobilePrompt = false,
            isProfileOfflineCached = true,
            shouldBootstrapRemote = false,
            shouldRefreshLocalCache = false,
          )
        }
      }

      is RemoteProfileFetchResult.ConfirmedMissing -> {
        // Server confirmed profile doc is missing: preserve draft/cached details rather than writing blanks,
        // and never auto-publish into publicUserDirectory (consent = false).
        val resolvedName = draftName ?: cachedName ?: fallbackName
        val resolvedMobile = draftMobile ?: cachedMobile ?: fallbackPhone.trim()
        ResolvedProfileSessionState(
          displayName = resolvedName,
          mobileNumber = resolvedMobile,
          directoryConsent = false,
          needsMobilePrompt = resolvedMobile.isBlank() && !promptDismissedForSession,
          isProfileOfflineCached = false,
          shouldBootstrapRemote = true,
          shouldRefreshLocalCache = false,
        )
      }

      is RemoteProfileFetchResult.ReadFailed -> {
        // Transient/offline/permission error: NEVER overwrite Firestore, NEVER refresh cache with partial data,
        // NEVER trigger needsMobilePrompt because we could not confirm the mobile is missing.
        val resolvedName = cachedName ?: draftName ?: fallbackName
        val resolvedMobile = cachedMobile ?: draftMobile ?: fallbackPhone.trim()
        val lastKnownConsent = cachedProfile?.lastKnownDirectoryConsent ?: false
        ResolvedProfileSessionState(
          displayName = resolvedName,
          mobileNumber = resolvedMobile,
          directoryConsent = lastKnownConsent,
          needsMobilePrompt = false,
          isProfileOfflineCached = true,
          shouldBootstrapRemote = false,
          shouldRefreshLocalCache = false,
        )
      }
    }
  }
}
