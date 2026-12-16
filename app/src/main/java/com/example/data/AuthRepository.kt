package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.config.FirebaseBackendState
import com.example.model.AuthProviderType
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
) {
  private val draftPrefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(DRAFT_PREFS_NAME, Context.MODE_PRIVATE)
  private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _authState = MutableStateFlow<AuthState>(AuthState.CheckingSession)
  val authState: StateFlow<AuthState> = _authState.asStateFlow()

  private var adminListener: ListenerRegistration? = null
  private var profileListener: ListenerRegistration? = null
  private var mobilePromptDismissedForSession = false

  init {
    initializeSession()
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
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Offline or transient refresh issue: fall back to current token claims gracefully
      }
    }

    val refreshed = auth.currentUser
    if (refreshed == null) {
      _authState.value = AuthState.Unauthenticated()
      return
    }

    if (!isUserVerified(refreshed)) {
      _authState.value =
        AuthState.EmailVerificationPending(
          uid = refreshed.uid,
          email = refreshed.email.orEmpty(),
          displayName = refreshed.displayName.orEmpty(),
        )
      return
    }

    enterAuthenticatedSession(auth, firestore, refreshed, fetchAdminFromServer = false)
  }

  suspend fun signInWithEmail(email: String, password: String): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException("Firebase සැකසීම සම්පූර්ණ කර නොමැත."))

    val cleanEmail = email.trim()
    val emailErr = AuthValidation.validateEmail(cleanEmail)
    if (emailErr != null) {
      return Result.failure(IllegalArgumentException(emailErr))
    }
    if (password.isEmpty()) {
      return Result.failure(IllegalArgumentException("මුරපදය ඇතුළත් කරන්න."))
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(
        IllegalStateException("අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න. පිවිසීමට අන්තර්ජාලය අවශ්‍ය වේ.")
      )
    }

    return try {
      val authResult = ready.auth.signInWithEmailAndPassword(cleanEmail, password).await()
      val user =
        authResult.user ?: return Result.failure(IllegalStateException("පිවිසීම අසාර්ථක විය."))

      try {
        user.reload().await()
      } catch (_: Exception) {
      }

      if (!isUserVerified(user)) {
        _authState.value =
          AuthState.EmailVerificationPending(
            uid = user.uid,
            email = user.email ?: cleanEmail,
            displayName = user.displayName.orEmpty(),
            statusMessage =
              "පිවිසීමට පෙර ඔබගේ විද්‍යුත් තැපෑල සත්‍යාපනය (Verify Email) කළ යුතුය.",
          )
        return Result.success(Unit)
      }

      mobilePromptDismissedForSession = false
      enterAuthenticatedSession(ready.auth, ready.firestore, user, fetchAdminFromServer = true)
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
        ?: return Result.failure(IllegalStateException("Firebase සැකසීම සම්පූර්ණ කර නොමැත."))

    AuthValidation.validateFullName(fullName)?.let {
      return Result.failure(IllegalArgumentException(it))
    }
    AuthValidation.validateEmail(email)?.let {
      return Result.failure(IllegalArgumentException(it))
    }
    AuthValidation.validateMobileNumber(mobileNumber, required = true)?.let {
      return Result.failure(IllegalArgumentException(it))
    }
    AuthValidation.validatePassword(password)?.let {
      return Result.failure(IllegalArgumentException(it))
    }
    AuthValidation.validateConfirmPassword(password, confirmPassword)?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(
        IllegalStateException("ගිණුම සෑදීමට අන්තර්ජාල සම්බන්ධතාව අවශ්‍ය වේ.")
      )
    }

    val cleanName = fullName.trim()
    val cleanEmail = email.trim()
    val cleanMobile = AuthValidation.normalizeMobileNumber(mobileNumber)

    return try {
      val authResult = ready.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
      val user =
        authResult.user
          ?: return Result.failure(IllegalStateException("ගිණුම සෑදීම අසාර්ථක විය."))

      try {
        user.updateProfile(userProfileChangeRequest { displayName = cleanName }).await()
      } catch (_: Exception) {
      }

      // Persist local draft until user clicks email verification link (Firestore rules require verified email)
      savePendingDraft(user.uid, cleanName, cleanMobile)

      var verificationSentMsg =
        "සත්‍යාපන සබැඳිය (Verification Link) $cleanEmail වෙත යවා ඇත. එය Click කිරීමෙන් පසු 'සත්‍යාපනය පරීක්ෂා කරන්න' ඔබන්න."
      var sendError = false
      try {
        user.sendEmailVerification().await()
      } catch (e: Exception) {
        sendError = true
        verificationSentMsg =
          "ගිණුම සාදන ලදී, නමුත් සත්‍යාපන Email යැවීමේදී ගැටළුවක් ඇති විය: ${mapAuthError(e)}"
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
        ?: return Result.failure(IllegalStateException("Firebase සැකසීම සම්පූර්ණ කර නොමැත."))

    if (idToken.isBlank()) {
      return Result.failure(IllegalArgumentException("Google Token ලබා ගැනීම අසාර්ථක විය."))
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(
        IllegalStateException("Google මඟින් පිවිසීමට අන්තර්ජාල සම්බන්ධතාව අවශ්‍ය වේ.")
      )
    }

    return try {
      val credential = GoogleAuthProvider.getCredential(idToken, null)
      val authResult = ready.auth.signInWithCredential(credential).await()
      val user =
        authResult.user
          ?: return Result.failure(IllegalStateException("Google පිවිසීම අසාර්ථක විය."))

      mobilePromptDismissedForSession = false
      enterAuthenticatedSession(ready.auth, ready.firestore, user, fetchAdminFromServer = true)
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
        ?: return Result.failure(IllegalStateException("Firebase සැකසීම සම්පූර්ණ කර නොමැත."))
    val user =
      ready.auth.currentUser
        ?: return Result.failure(IllegalStateException("වලංගු පරිශීලක සැසියක් නොමැත."))

    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException("අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න."))
    }

    return try {
      user.reload().await()
      // Force ID token refresh so Firestore immediately receives email_verified=true claim
      user.getIdToken(true).await()
      val refreshedUser = ready.auth.currentUser ?: user
      if (isUserVerified(refreshedUser)) {
        mobilePromptDismissedForSession = false
        enterAuthenticatedSession(ready.auth, ready.firestore, refreshedUser, fetchAdminFromServer = true)
        Result.success(true)
      } else {
        _authState.value =
          AuthState.EmailVerificationPending(
            uid = refreshedUser.uid,
            email = refreshedUser.email.orEmpty(),
            displayName = refreshedUser.displayName.orEmpty(),
            statusMessage =
              "විද්‍යුත් තැපෑල තවම සත්‍යාපනය කර නොමැත. කරුණාකර Inbox හෝ Spam පරීක්ෂා කර සබැඳිය Click කරන්න.",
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

  suspend fun resendVerificationEmail(): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException("Firebase සැකසීම සම්පූර්ණ කර නොමැත."))
    val user =
      ready.auth.currentUser
        ?: return Result.failure(IllegalStateException("වලංගු පරිශීලක සැසියක් නොමැත."))

    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException("අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න."))
    }

    return try {
      user.sendEmailVerification().await()
      _authState.value =
        AuthState.EmailVerificationPending(
          uid = user.uid,
          email = user.email.orEmpty(),
          displayName = user.displayName.orEmpty(),
          statusMessage = "නව සත්‍යාපන Email පණිවිඩයක් ${user.email.orEmpty()} වෙත යවන ලදී.",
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
        ?: return Result.failure(IllegalStateException("Firebase සැකසීම සම්පූර්ණ කර නොමැත."))

    val cleanEmail = email.trim()
    AuthValidation.validateEmail(cleanEmail)?.let {
      return Result.failure(IllegalArgumentException(it))
    }
    if (!networkMonitor.isCurrentlyOnline()) {
      return Result.failure(IllegalStateException("අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න."))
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

  suspend fun updateOwnProfile(displayName: String, mobileNumber: String): Result<Unit> {
    val ready =
      backendState as? FirebaseBackendState.Ready
        ?: return Result.failure(IllegalStateException("Firebase සැකසීම සම්පූර්ණ කර නොමැත."))
    val user =
      ready.auth.currentUser
        ?: return Result.failure(IllegalStateException("පිවිසීම අවශ්‍ය වේ."))

    AuthValidation.validateFullName(displayName)?.let {
      return Result.failure(IllegalArgumentException(it))
    }
    AuthValidation.validateMobileNumber(mobileNumber, required = true)?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    val cleanName = displayName.trim()
    val cleanMobile = AuthValidation.normalizeMobileNumber(mobileNumber)
    val payload =
      mapOf(
        UserProfile.FIELD_DISPLAY_NAME to cleanName,
        UserProfile.FIELD_MOBILE_NUMBER to cleanMobile,
      )

    return try {
      ready.firestore
        .collection(UserProfile.COLLECTION_USER_PROFILES)
        .document(user.uid)
        .set(payload)
        .await()

      try {
        if (user.displayName != cleanName) {
          user.updateProfile(userProfileChangeRequest { this.displayName = cleanName }).await()
        }
      } catch (_: Exception) {
      }

      clearPendingDraft(user.uid)
      val current = _authState.value as? AuthState.Authenticated
      if (current != null && current.uid == user.uid) {
        _authState.value =
          current.copy(
            displayName = cleanName,
            mobileNumber = cleanMobile,
            needsMobilePrompt = false,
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
    val providerType = detectProviderType(user)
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

    var resolvedName =
      draft?.first?.takeIf { it.isNotBlank() }
        ?: user.displayName?.takeIf { it.isNotBlank() }
        ?: email.substringBefore("@").ifBlank { "නිලධාරී" }
    var resolvedMobile = draft?.second?.takeIf { it.isNotBlank() } ?: user.phoneNumber.orEmpty()

    try {
      val profileRef = firestore.collection(UserProfile.COLLECTION_USER_PROFILES).document(uid)
      val existingProfile =
        try {
          if (networkMonitor.isCurrentlyOnline()) profileRef.get(Source.SERVER).await()
          else profileRef.get().await()
        } catch (_: Exception) {
          null
        }

      if (existingProfile != null && existingProfile.exists()) {
        val remoteName = existingProfile.getString(UserProfile.FIELD_DISPLAY_NAME).orEmpty().trim()
        val remoteMobile =
          existingProfile.getString(UserProfile.FIELD_MOBILE_NUMBER).orEmpty().trim()
        if (remoteName.isNotBlank()) resolvedName = remoteName
        if (remoteMobile.isNotBlank()) resolvedMobile = remoteMobile
      } else if (networkMonitor.isCurrentlyOnline()) {
        val payload =
          mapOf(
            UserProfile.FIELD_DISPLAY_NAME to resolvedName.take(200),
            UserProfile.FIELD_MOBILE_NUMBER to resolvedMobile.take(40),
          )
        profileRef.set(payload).await()
      }
    } catch (_: Exception) {
      // Do not fail session login if profile bootstrap hits transient error; listener will sync
    }

    _authState.value =
      AuthState.Authenticated(
        uid = uid,
        email = email,
        displayName = resolvedName,
        mobileNumber = resolvedMobile,
        role = resolvedRole,
        providerType = providerType,
        needsMobilePrompt = resolvedMobile.isBlank() && !mobilePromptDismissedForSession,
      )

    attachSessionListeners(auth, firestore, uid)
  }

  private fun attachSessionListeners(
    auth: FirebaseAuth,
    firestore: FirebaseFirestore,
    uid: String,
  ) {
    adminListener?.remove()
    profileListener?.remove()

    adminListener =
      firestore
        .collection(UserProfile.COLLECTION_ADMIN_USERS)
        .document(uid)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
          if (error != null) {
            if (error.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
              revokeAndSignOut(
                auth,
                "ඔබගේ පිවිසුම් සැසිය කල් ඉකුත් වී ඇත. කරුණාකර නැවත පිවිසෙන්න.",
              )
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

          val newRole =
            if (!snapshot.metadata.isFromCache) {
              if (isActiveAdmin) UserRole.ADMIN else UserRole.USER
            } else {
              if (isActiveAdmin) UserRole.ADMIN else UserRole.USER
            }

          updateAuthenticatedState { it.copy(role = newRole) }
        }

    profileListener =
      firestore
        .collection(UserProfile.COLLECTION_USER_PROFILES)
        .document(uid)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
          if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
          val remoteName = snapshot.getString(UserProfile.FIELD_DISPLAY_NAME).orEmpty().trim()
          val remoteMobile = snapshot.getString(UserProfile.FIELD_MOBILE_NUMBER).orEmpty().trim()
          updateAuthenticatedState { current ->
            current.copy(
              displayName = remoteName.ifBlank { current.displayName },
              mobileNumber = remoteMobile,
              needsMobilePrompt = remoteMobile.isBlank() && !mobilePromptDismissedForSession,
            )
          }
        }
  }

  private fun updateAuthenticatedState(transform: (AuthState.Authenticated) -> AuthState.Authenticated) {
    val current = _authState.value as? AuthState.Authenticated ?: return
    _authState.value = transform(current)
  }

  private fun revokeAndSignOut(auth: FirebaseAuth, reason: String) {
    adminListener?.remove()
    adminListener = null
    profileListener?.remove()
    profileListener = null
    auth.signOut()
    _authState.value = AuthState.Unauthenticated(message = reason, isError = true)
  }

  suspend fun signOut(message: String? = null, isError: Boolean = false) {
    withContext(NonCancellable) {
      adminListener?.remove()
      adminListener = null
      profileListener?.remove()
      profileListener = null
      mobilePromptDismissedForSession = false
      (backendState as? FirebaseBackendState.Ready)?.auth?.signOut()
      _authState.value = AuthState.Unauthenticated(message = message, isError = isError)
    }
  }

  private fun isUserVerified(user: FirebaseUser): Boolean {
    if (user.isEmailVerified) return true
    if (user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) return true
    if (!user.phoneNumber.isNullOrBlank()) return true
    return false
  }

  private fun detectProviderType(user: FirebaseUser): AuthProviderType {
    return when {
      user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } ->
        AuthProviderType.GOOGLE
      !user.phoneNumber.isNullOrBlank() -> AuthProviderType.PHONE
      else -> AuthProviderType.EMAIL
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
      is FirebaseAuthWeakPasswordException -> "මුරපදය දුර්වලයි — අවම වශයෙන් අක්ෂර 6 ක් භාවිත කරන්න."
      is FirebaseAuthUserCollisionException ->
        "මෙම විද්‍යුත් තැපෑලෙන් දැනටමත් ගිණුමක් ඇත. කරුණාකර පිවිසීම (Sign In) භාවිත කරන්න."
      is FirebaseAuthInvalidUserException,
      is FirebaseAuthInvalidCredentialsException -> "විද්‍යුත් තැපෑල හෝ මුරපදය වැරදියි."
      is FirebaseNetworkException -> "අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න."
      is FirebaseTooManyRequestsException ->
        "බොහෝ උත්සාහයන් ඇත. මොහොතකින් නැවත උත්සාහ කරන්න."
      is FirebaseFirestoreException -> {
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "අනුමැතිය නොමැත — මෙම ක්‍රියාව සඳහා ප්‍රවේශ අවසර නොමැත."
          FirebaseFirestoreException.Code.UNAVAILABLE -> "අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න."
          else -> "ප්‍රවේශ පරීක්ෂාවේදී දෝෂයක් ඇති විය: ${error.localizedMessage ?: "නොදන්නා දෝෂයකි"}"
        }
      }
      else -> error.localizedMessage ?: "පිවිසීමේදී දෝෂයක් ඇති විය."
    }
  }

  companion object {
    private const val DRAFT_PREFS_NAME = "kegalle_auth_profile_drafts"
  }
}
