package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.config.FirebaseBackendState
import com.example.config.LanguageManager
import com.example.model.AuthState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository(
  context: Context,
  private val backendState: FirebaseBackendState,
  private val networkMonitor: NetworkMonitor,
  private val profileCacheStore: ProfileCacheStore = SharedPreferencesProfileCacheStore(context),
) {
  private val appContext: Context = context.applicationContext
  private val draftPrefs: SharedPreferences =
    appContext.getSharedPreferences(DRAFT_PREFS_NAME, Context.MODE_PRIVATE)
  private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _authState = MutableStateFlow<AuthState>(AuthState.CheckingSession)
  val authState: StateFlow<AuthState> = _authState.asStateFlow()

  private var adminListener: ListenerRegistration? = null
  private var profileListener: ListenerRegistration? = null
  private var mobilePromptDismissedForSession = false

  init {
    initializeSession()
  }

  private fun str(resId: Int, vararg args: Any): String =
    LanguageManager.getString(appContext, resId, *args)

  private fun clearSessionListeners() {
    adminListener?.remove()
    adminListener = null
    profileListener?.remove()
    profileListener = null
  }

  private fun initializeSession() {
    when (backendState) {
      is FirebaseBackendState.SetupRequired -> {
        _authState.value =
          AuthState.SetupRequired(
            missingKeys = backendState.missingKeys,
            detail = backendState.errorDetail,
          )
      }
      is FirebaseBackendState.Ready -> {
        val currentUser = backendState.auth.currentUser
        if (currentUser == null) {
          _authState.value = AuthState.Unauthenticated()
        } else {
          repoScope.launch {
            restoreExistingUserSession(backendState.auth, backendState.firestore, currentUser)
          }
        }
      }
    }
  }

  private suspend fun restoreExistingUserSession(
    auth: FirebaseAuth,
    firestore: FirebaseFirestore,
    currentUser: FirebaseUser,
  ) {
    if (networkMonitor.isCurrentlyOnline()) {
      try {
        currentUser.reload().await()
        currentUser.getIdToken(true).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Offline or transient refresh issue: fall back to current token claims gracefully
      }
    }

    val refreshed = auth.currentUser
    if (refreshed == null) {
      clearSessionListeners()
      _authState.value = AuthState.Unauthenticated()
      return
    }

    val decision =
      AuthSessionPolicy.evaluateSignInGate(
        signedInViaGoogle = false,
        providerIds = refreshed.providerData.map { it.providerId },
        isEmailVerified = refreshed.isEmailVerified,
        phoneNumber = refreshed.phoneNumber,
      )
    if (decision == VerificationGateDecision.REQUIRE_EMAIL_VERIFICATION) {
      clearSessionListeners()
      _authState.value =
        AuthState.EmailVerificationPending(
          uid = refreshed.uid,
          email = refreshed.email.orEmpty(),
          displayName = refreshed.displayName.orEmpty(),
        )
      return
    }

    enterAuthenticatedSession(
      auth = auth,
      firestore = firestore,
      user = refreshed,
      fetchAdminFromServer = networkMonitor.isCurrentlyOnline(),
    )
  }

  suspend fun signInWithEmail(email: String, password: String): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException(str(R.string.error_firebase_not_configured)))

    val cleanEmail = email.trim()
    AuthValidation.validateEmailError(cleanEmail)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }
    if (password.isEmpty()) {
      return Result.failure(IllegalArgumentException(str(R.string.error_password_empty)))
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException(str(R.string.error_login_requires_internet)))
    }

    return try {
      clearSessionListeners()
      mobilePromptDismissedForSession = false
      val authResult = ready.auth.signInWithEmailAndPassword(cleanEmail, password).await()
      val user =
        authResult.user ?: return Result.failure(IllegalStateException(str(R.string.error_login_failed)))

      try {
        user.reload().await()
        user.getIdToken(true).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
      }

      val freshUser = ready.auth.currentUser ?: user
      val decision =
        AuthSessionPolicy.evaluateSignInGate(
          signedInViaGoogle = false,
          providerIds = freshUser.providerData.map { it.providerId },
          isEmailVerified = freshUser.isEmailVerified,
          phoneNumber = freshUser.phoneNumber,
        )
      if (decision == VerificationGateDecision.REQUIRE_EMAIL_VERIFICATION) {
        _authState.value =
          AuthState.EmailVerificationPending(
            uid = freshUser.uid,
            email = freshUser.email ?: cleanEmail,
            displayName = freshUser.displayName.orEmpty(),
            statusMessage = str(R.string.verify_email_pending_notice),
          )
        return Result.success(Unit)
      }

      enterAuthenticatedSession(ready.auth, ready.firestore, freshUser, fetchAdminFromServer = true)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }
  }

  suspend fun registerWithEmail(
    fullName: String,
    email: String,
    mobileNumber: String,
    password: String,
    confirmPassword: String,
  ): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException(str(R.string.error_firebase_not_configured)))

    AuthValidation.validateFullNameError(fullName)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }
    AuthValidation.validateEmailError(email)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }
    AuthValidation.validateMobileNumberError(mobileNumber, required = true)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }
    AuthValidation.validatePasswordError(password)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }
    AuthValidation.validateConfirmPasswordError(password, confirmPassword)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }

    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException(str(R.string.error_register_requires_internet)))
    }

    val cleanName = fullName.trim()
    val cleanEmail = email.trim()
    val cleanMobile = AuthValidation.normalizeMobileNumber(mobileNumber)

    return try {
      clearSessionListeners()
      mobilePromptDismissedForSession = false
      val authResult = ready.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
      val user =
        authResult.user
          ?: return Result.failure(IllegalStateException(str(R.string.error_register_failed)))

      try {
        user.updateProfile(userProfileChangeRequest { displayName = cleanName }).await()
      } catch (_: Exception) {
      }

      // Persist local draft until user clicks email verification link (Firestore rules require verified email)
      savePendingDraft(user.uid, cleanName, cleanMobile)

      var verificationSentMsg = str(R.string.verify_email_sent_notice, cleanEmail)
      var sendError = false
      try {
        user.sendEmailVerification().await()
      } catch (e: Exception) {
        sendError = true
        verificationSentMsg = str(R.string.verify_email_send_failed, mapAuthError(e))
      }

      _authState.value =
        AuthState.EmailVerificationPending(
          uid = user.uid,
          email = cleanEmail,
          displayName = cleanName,
          statusMessage = verificationSentMsg,
          isError = sendError,
        )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }
  }

  suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException(str(R.string.error_firebase_not_configured)))

    if (idToken.isBlank()) {
      return Result.failure(IllegalArgumentException(str(R.string.error_google_empty_token)))
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException(str(R.string.error_google_requires_internet)))
    }

    return try {
      clearSessionListeners()
      mobilePromptDismissedForSession = false
      val credential = GoogleAuthProvider.getCredential(idToken, null)
      val authResult = ready.auth.signInWithCredential(credential).await()
      val user =
        authResult.user
          ?: return Result.failure(IllegalStateException(str(R.string.error_google_signin_failed)))

      try {
        user.reload().await()
        user.getIdToken(true).await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
      }

      val freshUser = ready.auth.currentUser ?: user
      // Google-authenticated sessions skip email verification unconditionally.
      val decision =
        AuthSessionPolicy.evaluateSignInGate(
          signedInViaGoogle = true,
          providerIds = freshUser.providerData.map { it.providerId },
          isEmailVerified = freshUser.isEmailVerified,
          phoneNumber = freshUser.phoneNumber,
        )
      if (decision == VerificationGateDecision.ALLOW_ACCESS) {
        enterAuthenticatedSession(ready.auth, ready.firestore, freshUser, fetchAdminFromServer = true)
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }
  }

  suspend fun refreshEmailVerification(): Result<Boolean> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException(str(R.string.error_firebase_not_configured)))
    val user =
      ready.auth.currentUser
        ?: return Result.failure(IllegalStateException(str(R.string.error_no_active_session)))

    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException(str(R.string.error_check_internet)))
    }

    return try {
      user.reload().await()
      // Force ID token refresh so Firestore immediately receives email_verified=true claim
      user.getIdToken(true).await()
      val refreshedUser = ready.auth.currentUser ?: user
      val verified =
        AuthSessionPolicy.isVerifiedSession(
          providerIds = refreshedUser.providerData.map { it.providerId },
          isEmailVerified = refreshedUser.isEmailVerified,
          phoneNumber = refreshedUser.phoneNumber,
        )
      if (verified) {
        mobilePromptDismissedForSession = false
        enterAuthenticatedSession(ready.auth, ready.firestore, refreshedUser, fetchAdminFromServer = true)
        Result.success(true)
      } else {
        _authState.value =
          AuthState.EmailVerificationPending(
            uid = refreshedUser.uid,
            email = refreshedUser.email.orEmpty(),
            displayName = refreshedUser.displayName.orEmpty(),
            statusMessage = str(R.string.verify_email_not_yet),
            isError = true,
          )
        Result.success(false)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }
  }

  /**
   * Silently checks verification when app returns to foreground while on EmailVerificationPending.
   * Never emits an error banner if the user hasn't clicked the link yet.
   */
  suspend fun checkEmailVerifiedSilentlyOnResume() {
    if (_authState.value !is AuthState.EmailVerificationPending) return
    if (!networkMonitor.isCurrentlyOnline()) return
    val ready = backendState as? FirebaseBackendState.Ready ?: return
    val user = ready.auth.currentUser ?: return
    try {
      user.reload().await()
      user.getIdToken(true).await()
      val freshUser = ready.auth.currentUser ?: user
      val verified =
        AuthSessionPolicy.isVerifiedSession(
          providerIds = freshUser.providerData.map { it.providerId },
          isEmailVerified = freshUser.isEmailVerified,
          phoneNumber = freshUser.phoneNumber,
        )
      if (verified) {
        mobilePromptDismissedForSession = false
        enterAuthenticatedSession(ready.auth, ready.firestore, freshUser, fetchAdminFromServer = true)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
    }
  }

  suspend fun resendVerificationEmail(): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException(str(R.string.error_firebase_not_configured)))
    val user =
      ready.auth.currentUser
        ?: return Result.failure(IllegalStateException(str(R.string.error_no_active_session)))

    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException(str(R.string.error_check_internet)))
    }

    return try {
      user.sendEmailVerification().await()
      _authState.value =
        AuthState.EmailVerificationPending(
          uid = user.uid,
          email = user.email.orEmpty(),
          displayName = user.displayName.orEmpty(),
          statusMessage = str(R.string.verify_email_resent, user.email.orEmpty()),
          isError = false,
        )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }
  }

  suspend fun sendPasswordReset(email: String): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException(str(R.string.error_firebase_not_configured)))

    val cleanEmail = email.trim()
    AuthValidation.validateEmailError(cleanEmail)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException(str(R.string.error_check_internet)))
    }

    return try {
      ready.auth.sendPasswordResetEmail(cleanEmail).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }
  }

  /**
   * Updates user's own private profile (`userProfiles/{uid}`) and atomically synchronizes
   * `publicUserDirectory/{randomDocId}` + `userDirectoryOwners/{uid}` according to explicit
   * user consent (`directoryConsent`).
   */
  suspend fun updateOwnProfile(
    displayName: String,
    mobileNumber: String,
    directoryConsent: Boolean = false,
  ): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException(str(R.string.error_firebase_not_configured)))
    val user =
      ready.auth.currentUser
        ?: return Result.failure(IllegalStateException(str(R.string.error_login_required)))

    AuthValidation.validateFullNameError(displayName)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }
    AuthValidation.validateMobileNumberError(mobileNumber, required = true)?.let { err ->
      return Result.failure(IllegalArgumentException(str(err.resId)))
    }

    val cleanName = displayName.trim()
    val cleanMobile = AuthValidation.normalizeMobileNumber(mobileNumber)
    val currentAuth = _authState.value as? AuthState.Authenticated
    val consentWasEnabled = currentAuth?.directoryConsent == true

    val profileRef =
      ready.firestore.collection(UserProfile.COLLECTION_USER_PROFILES).document(user.uid)
    val ownerRef =
      ready.firestore.collection(UserProfile.COLLECTION_USER_DIRECTORY_OWNERS).document(user.uid)
    val publicCollection =
      ready.firestore.collection(UserProfile.COLLECTION_PUBLIC_USER_DIRECTORY)

    return try {
      val ownerSnap =
        try {
          if (networkMonitor.isCurrentlyOnline()) ownerRef.get(Source.SERVER).await()
          else ownerRef.get().await()
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          null
        }
      val existingPublicDocId =
        ownerSnap?.getString(UserProfile.FIELD_PUBLIC_DOC_ID)?.takeIf { it.isNotBlank() }

      val involvesPublicDirectory =
        directoryConsent || consentWasEnabled || existingPublicDocId != null || ownerSnap?.exists() == true
      if (involvesPublicDirectory && !networkMonitor.isCurrentlyOnline()) {
        return Result.failure(
          IllegalStateException(str(R.string.profile_directory_consent_requires_internet))
        )
      }

      val profilePayload =
        mapOf(
          UserProfile.FIELD_DISPLAY_NAME to cleanName,
          UserProfile.FIELD_MOBILE_NUMBER to cleanMobile,
          UserProfile.FIELD_DIRECTORY_CONSENT to directoryConsent,
        )

      if (directoryConsent) {
        val existingPublicSnap =
          if (existingPublicDocId != null) {
            try {
              publicCollection.document(existingPublicDocId).get(Source.SERVER).await()
            } catch (e: CancellationException) {
              throw e
            } catch (_: Exception) {
              null
            }
          } else {
            null
          }
        val existingCreatedAt = existingPublicSnap?.getTimestamp(UserProfile.FIELD_CREATED_AT)

        if (existingPublicDocId != null && existingPublicSnap?.exists() == true && existingCreatedAt != null) {
          val publicRef = publicCollection.document(existingPublicDocId)
          val batch = ready.firestore.batch()
          batch.set(profileRef, profilePayload)
          batch.update(ownerRef, mapOf(UserProfile.FIELD_UPDATED_AT to FieldValue.serverTimestamp()))
          batch.set(
            publicRef,
            mapOf(
              UserProfile.FIELD_DISPLAY_NAME to cleanName,
              UserProfile.FIELD_MOBILE_NUMBER to cleanMobile,
              UserProfile.FIELD_CREATED_AT to existingCreatedAt,
              UserProfile.FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            ),
          )
          batch.commit().await()
        } else {
          // Clean up any stale owner mapping if its public doc no longer existed
          if (ownerSnap?.exists() == true) {
            ownerRef.delete().await()
          }
          val newPublicRef = publicCollection.document()
          val batch = ready.firestore.batch()
          batch.set(profileRef, profilePayload)
          batch.set(
            ownerRef,
            mapOf(
              UserProfile.FIELD_PUBLIC_DOC_ID to newPublicRef.id,
              UserProfile.FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            ),
          )
          batch.set(
            newPublicRef,
            mapOf(
              UserProfile.FIELD_DISPLAY_NAME to cleanName,
              UserProfile.FIELD_MOBILE_NUMBER to cleanMobile,
              UserProfile.FIELD_CREATED_AT to FieldValue.serverTimestamp(),
              UserProfile.FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            ),
          )
          batch.commit().await()
        }
      } else {
        val batch = ready.firestore.batch()
        batch.set(profileRef, profilePayload)
        if (existingPublicDocId != null) {
          batch.delete(publicCollection.document(existingPublicDocId))
        }
        if (ownerSnap?.exists() == true || existingPublicDocId != null) {
          batch.delete(ownerRef)
        }
        batch.commit().await()
      }

      try {
        if (user.displayName != cleanName) {
          user.updateProfile(userProfileChangeRequest { this.displayName = cleanName }).await()
        }
      } catch (_: Exception) {
      }

      clearPendingDraft(user.uid)
      // Persist UID-scoped local continuity cache only after Firestore batch/transaction succeeds.
      profileCacheStore.save(
        uid = user.uid,
        displayName = cleanName,
        mobileNumber = cleanMobile,
        lastKnownDirectoryConsent = directoryConsent,
      )
      val current = _authState.value as? AuthState.Authenticated
      if (current != null && current.uid == user.uid) {
        _authState.value =
          current.copy(
            displayName = cleanName,
            mobileNumber = cleanMobile,
            directoryConsent = directoryConsent,
            needsMobilePrompt = false,
            isProfileOfflineCached = false,
          )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }
  }

  fun dismissMobilePromptForSession() {
    mobilePromptDismissedForSession = true
    val current = _authState.value as? AuthState.Authenticated ?: return
    if (current.needsMobilePrompt) {
      _authState.value = current.copy(needsMobilePrompt = false)
    }
  }

  private suspend fun enterAuthenticatedSession(
    auth: FirebaseAuth,
    firestore: FirebaseFirestore,
    user: FirebaseUser,
    fetchAdminFromServer: Boolean,
  ) {
    val providerType =
      AuthSessionPolicy.detectProviderType(
        providerIds = user.providerData.map { it.providerId },
        phoneNumber = user.phoneNumber,
      )
    val uid = user.uid
    val email = user.email.orEmpty()
    val draft = consumePendingDraft(uid)

    var resolvedRole = UserRole.USER
    if (fetchAdminFromServer && networkMonitor.isCurrentlyOnline()) {
      resolvedRole =
        try {
          val adminDoc =
            firestore
              .collection(UserProfile.COLLECTION_ADMIN_USERS)
              .document(uid)
              .get(Source.SERVER)
              .await()
          if (
            adminDoc.exists() &&
              adminDoc.getString(UserProfile.FIELD_ROLE) == UserProfile.ROLE_ADMIN_VALUE &&
              adminDoc.getBoolean(UserProfile.FIELD_ACTIVE) == true
          ) {
            UserRole.ADMIN
          } else {
            UserRole.USER
          }
        } catch (_: Exception) {
          UserRole.USER
        }
    }

    val fallbackName =
      user.displayName?.takeIf { it.isNotBlank() }
        ?: email.substringBefore("@").ifBlank { str(R.string.default_officer_fallback) }
    val fallbackPhone = user.phoneNumber.orEmpty()
    val cachedProfile = profileCacheStore.get(uid)

    val profileRef = firestore.collection(UserProfile.COLLECTION_USER_PROFILES).document(uid)
    val remoteFetchResult = fetchRemoteProfileState(profileRef)

    val resolved =
      ProfileResolutionPolicy.resolve(
        remoteResult = remoteFetchResult,
        cachedProfile = cachedProfile,
        pendingDraft = draft,
        fallbackName = fallbackName,
        fallbackPhone = fallbackPhone,
        promptDismissedForSession = mobilePromptDismissedForSession,
      )

    if (resolved.shouldRefreshLocalCache) {
      profileCacheStore.save(
        uid = uid,
        displayName = resolved.displayName,
        mobileNumber = resolved.mobileNumber,
        lastKnownDirectoryConsent = resolved.directoryConsent,
      )
    }

    if (resolved.shouldBootstrapRemote && networkMonitor.isCurrentlyOnline()) {
      try {
        // Server confirmed document was missing: safely bootstrap private profile ONLY;
        // preserve any cached name/mobile and NEVER auto-publish into publicUserDirectory.
        val payload =
          mapOf(
            UserProfile.FIELD_DISPLAY_NAME to resolved.displayName.take(200),
            UserProfile.FIELD_MOBILE_NUMBER to resolved.mobileNumber.take(40),
            UserProfile.FIELD_DIRECTORY_CONSENT to false,
          )
        profileRef.set(payload).await()
        profileCacheStore.save(
          uid = uid,
          displayName = resolved.displayName.take(200),
          mobileNumber = resolved.mobileNumber.take(40),
          lastKnownDirectoryConsent = false,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Do not fail session login if private bootstrap hits a transient error.
      }
    }

    _authState.value =
      AuthState.Authenticated(
        uid = uid,
        email = email,
        displayName = resolved.displayName,
        mobileNumber = resolved.mobileNumber,
        role = resolvedRole,
        providerType = providerType,
        directoryConsent = resolved.directoryConsent,
        needsMobilePrompt = resolved.needsMobilePrompt,
        isProfileOfflineCached = resolved.isProfileOfflineCached,
      )

    attachSessionListeners(auth, firestore, uid)
  }

  private suspend fun fetchRemoteProfileState(
    profileRef: com.google.firebase.firestore.DocumentReference
  ): RemoteProfileFetchResult {
    if (networkMonitor.isCurrentlyOnline()) {
      try {
        val serverSnap = profileRef.get(Source.SERVER).await()
        return if (serverSnap.exists()) {
          RemoteProfileFetchResult.Found(
            displayName = serverSnap.getString(UserProfile.FIELD_DISPLAY_NAME).orEmpty().trim(),
            mobileNumber = serverSnap.getString(UserProfile.FIELD_MOBILE_NUMBER).orEmpty().trim(),
            directoryConsent = serverSnap.getBoolean(UserProfile.FIELD_DIRECTORY_CONSENT) == true,
            isFromCache = false,
          )
        } else {
          RemoteProfileFetchResult.ConfirmedMissing
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // Server read failed (offline/timeout/permission/transient): try Firestore local cache ONLY as a read-only fallback.
        return try {
          val cacheSnap = profileRef.get(Source.CACHE).await()
          if (cacheSnap.exists()) {
            RemoteProfileFetchResult.Found(
              displayName = cacheSnap.getString(UserProfile.FIELD_DISPLAY_NAME).orEmpty().trim(),
              mobileNumber = cacheSnap.getString(UserProfile.FIELD_MOBILE_NUMBER).orEmpty().trim(),
              directoryConsent = cacheSnap.getBoolean(UserProfile.FIELD_DIRECTORY_CONSENT) == true,
              isFromCache = true,
            )
          } else {
            RemoteProfileFetchResult.ReadFailed(e.localizedMessage)
          }
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Exception) {
          RemoteProfileFetchResult.ReadFailed(e.localizedMessage)
        }
      }
    } else {
      return try {
        val cacheSnap = profileRef.get(Source.CACHE).await()
        if (cacheSnap.exists()) {
          RemoteProfileFetchResult.Found(
            displayName = cacheSnap.getString(UserProfile.FIELD_DISPLAY_NAME).orEmpty().trim(),
            mobileNumber = cacheSnap.getString(UserProfile.FIELD_MOBILE_NUMBER).orEmpty().trim(),
            directoryConsent = cacheSnap.getBoolean(UserProfile.FIELD_DIRECTORY_CONSENT) == true,
            isFromCache = true,
          )
        } else {
          RemoteProfileFetchResult.ReadFailed("Offline without local Firestore profile cache")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        RemoteProfileFetchResult.ReadFailed(e.localizedMessage)
      }
    }
  }

  private fun attachSessionListeners(
    auth: FirebaseAuth,
    firestore: FirebaseFirestore,
    uid: String,
  ) {
    clearSessionListeners()

    adminListener =
      firestore
        .collection(UserProfile.COLLECTION_ADMIN_USERS)
        .document(uid)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
          if (auth.currentUser?.uid != uid) return@addSnapshotListener
          if (error != null) {
            if (error.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
              revokeAndSignOut(auth, str(R.string.error_session_expired))
            } else if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              updateAuthenticatedState { it.copy(role = UserRole.USER) }
            }
            return@addSnapshotListener
          }

          if (snapshot == null) return@addSnapshotListener
          val isActiveAdmin =
            snapshot.exists() &&
              snapshot.getString(UserProfile.FIELD_ROLE) == UserProfile.ROLE_ADMIN_VALUE &&
              snapshot.getBoolean(UserProfile.FIELD_ACTIVE) == true

          val newRole = if (isActiveAdmin) UserRole.ADMIN else UserRole.USER
          updateAuthenticatedState { it.copy(role = newRole) }
        }

    profileListener =
      firestore
        .collection(UserProfile.COLLECTION_USER_PROFILES)
        .document(uid)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
          if (auth.currentUser?.uid != uid) return@addSnapshotListener
          if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
          val fromCache = snapshot.metadata.isFromCache
          val remoteName = snapshot.getString(UserProfile.FIELD_DISPLAY_NAME).orEmpty().trim()
          val remoteMobile = snapshot.getString(UserProfile.FIELD_MOBILE_NUMBER).orEmpty().trim()
          val remoteConsent = snapshot.getBoolean(UserProfile.FIELD_DIRECTORY_CONSENT) == true

          if (!fromCache) {
            val existingCached = profileCacheStore.get(uid)
            val safeName = remoteName.ifBlank { existingCached?.displayName.orEmpty() }
            profileCacheStore.save(
              uid = uid,
              displayName = safeName,
              mobileNumber = remoteMobile,
              lastKnownDirectoryConsent = remoteConsent,
            )
          }

          updateAuthenticatedState { current ->
            val mergedName = remoteName.ifBlank { current.displayName }
            val mergedMobile =
              if (fromCache && remoteMobile.isBlank()) current.mobileNumber else remoteMobile
            val mergedConsent =
              if (fromCache) current.directoryConsent else remoteConsent
            val shouldPromptMobile =
              !fromCache && mergedMobile.isBlank() && !mobilePromptDismissedForSession
            current.copy(
              displayName = mergedName,
              mobileNumber = mergedMobile,
              directoryConsent = mergedConsent,
              needsMobilePrompt = shouldPromptMobile,
              isProfileOfflineCached = fromCache,
            )
          }
        }
  }

  private fun updateAuthenticatedState(transform: (AuthState.Authenticated) -> AuthState.Authenticated) {
    val current = _authState.value as? AuthState.Authenticated ?: return
    _authState.value = transform(current)
  }

  private fun revokeAndSignOut(auth: FirebaseAuth, reason: String) {
    clearSessionListeners()
    auth.signOut()
    _authState.value = AuthState.Unauthenticated(message = reason, isError = true)
  }

  suspend fun signOut(message: String? = null, isError: Boolean = false) {
    withContext(NonCancellable) {
      clearSessionListeners()
      mobilePromptDismissedForSession = false
      (backendState as? FirebaseBackendState.Ready)?.auth?.signOut()
      _authState.value = AuthState.Unauthenticated(message = message, isError = isError)
    }
  }

  private fun savePendingDraft(uid: String, displayName: String, mobileNumber: String) {
    draftPrefs
      .edit()
      .putString("${uid}_name", displayName)
      .putString("${uid}_mobile", mobileNumber)
      .apply()
  }

  private fun consumePendingDraft(uid: String): Pair<String, String>? {
    val name = draftPrefs.getString("${uid}_name", null) ?: return null
    val mobile = draftPrefs.getString("${uid}_mobile", "").orEmpty()
    clearPendingDraft(uid)
    return name to mobile
  }

  private fun clearPendingDraft(uid: String) {
    draftPrefs.edit().remove("${uid}_name").remove("${uid}_mobile").apply()
  }

  private fun mapAuthError(error: Exception): String {
    return when (error) {
      is FirebaseAuthWeakPasswordException -> str(R.string.error_weak_password)
      is FirebaseAuthUserCollisionException -> str(R.string.error_email_collision)
      is FirebaseAuthInvalidUserException,
      is FirebaseAuthInvalidCredentialsException -> str(R.string.error_invalid_credentials)
      is FirebaseNetworkException -> str(R.string.error_check_internet)
      is FirebaseTooManyRequestsException -> str(R.string.error_too_many_requests)
      is FirebaseFirestoreException -> {
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED -> str(R.string.error_permission_denied)
          FirebaseFirestoreException.Code.UNAVAILABLE -> str(R.string.error_check_internet)
          else ->
            error.localizedMessage ?: str(R.string.error_generic_try_again)
        }
      }
      else -> error.localizedMessage ?: str(R.string.error_login_failed)
    }
  }

  companion object {
    private const val DRAFT_PREFS_NAME = "kegalle_auth_profile_drafts"
  }
}
