package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.config.AppLanguage
import com.example.config.LanguageManager
import com.example.data.ApkDownloadAndVerifyResult
import com.example.data.AuthRepository
import com.example.data.DefaultPhoneAuthGateway
import com.example.data.GitHubReleaseInfo
import com.example.data.GitHubUpdateRepository
import com.example.data.GoogleCredentialFetchResult
import com.example.data.GoogleSignInHelper
import com.example.data.NetworkMonitor
import com.example.data.PackageInstallEvent
import com.example.data.PackageInstallStartResult
import com.example.data.PackageUpdateInstaller
import com.example.data.PackageUpdateResultBus
import com.example.data.PackageUpdateSessionGateway
import com.example.data.PhoneOtpCapability
import com.example.data.UpdateCheckResult
import com.example.model.AuthState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class UpdateProgressStage {
  IDLE,
  CHECKING,
  DOWNLOADING,
  VERIFYING,
  APPLYING_UPDATE,
  REQUIRES_SYSTEM_CONFIRMATION,
  COMPLETED,
  FAILED,
}

sealed interface UpdateLaunchAction {
  data class LaunchIntent(
    val intent: Intent,
    val isPermissionSettings: Boolean = false,
  ) : UpdateLaunchAction
}

data class UpdateDialogUiState(
  val isVisible: Boolean = false,
  val isChecking: Boolean = false,
  val checkResult: UpdateCheckResult? = null,
  val isDownloading: Boolean = false,
  val downloadProgress: Float = 0f,
  val downloadError: String? = null,
  val verifiedApk: ApkDownloadAndVerifyResult.ReadyToInstall? = null,
  val stage: UpdateProgressStage = UpdateProgressStage.IDLE,
  val statusDetail: String? = null,
  val canRetry: Boolean = false,
  val activeSessionId: Int? = null,
) {
  val isVerificationInProgress: Boolean
    get() = stage == UpdateProgressStage.VERIFYING

  val isApplyingUpdate: Boolean
    get() = stage == UpdateProgressStage.APPLYING_UPDATE

  val isBusy: Boolean
    get() = isChecking || isDownloading || isVerificationInProgress || isApplyingUpdate
}

data class FeedbackBanner(
  val message: String,
  val isError: Boolean,
)

object UpdatePromptPolicy {
  const val RESUME_CHECK_COOLDOWN_MS = 60_000L

  fun shouldRunThrottledCheck(
    lastCheckElapsedMs: Long,
    nowMs: Long,
    cooldownMs: Long = RESUME_CHECK_COOLDOWN_MS,
  ): Boolean {
    return lastCheckElapsedMs <= 0L || (nowMs - lastCheckElapsedMs) >= cooldownMs
  }

  fun shouldAutoShowPrompt(
    promptedTags: Set<String>,
    tagName: String,
    isDialogCurrentlyVisible: Boolean,
  ): Boolean {
    if (isDialogCurrentlyVisible) return false
    if (tagName.isBlank()) return false
    return !promptedTags.contains(tagName)
  }
}

class MainViewModel(
  appContext: Context,
  private val authRepository: AuthRepository,
  private val networkMonitor: NetworkMonitor,
  private val updateRepository: GitHubUpdateRepository,
  private val updateSessionGateway: PackageUpdateSessionGateway =
    PackageUpdateInstaller(appContext, updateRepository),
) : ViewModel() {

  private val appCtx = appContext.applicationContext

  val authState: StateFlow<AuthState> = authRepository.authState
  val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
  val phoneOtpCapability: PhoneOtpCapability = DefaultPhoneAuthGateway().capability()

  private val _appLanguage = MutableStateFlow(LanguageManager.getSavedLanguage(appCtx))
  val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

  private val _isAuthBusy = MutableStateFlow(false)
  val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

  private val _authFeedback = MutableStateFlow<FeedbackBanner?>(null)
  val authFeedback: StateFlow<FeedbackBanner?> = _authFeedback.asStateFlow()

  private val _profileFeedback = MutableStateFlow<FeedbackBanner?>(null)
  val profileFeedback: StateFlow<FeedbackBanner?> = _profileFeedback.asStateFlow()

  private val _isProfileSaving = MutableStateFlow(false)
  val isProfileSaving: StateFlow<Boolean> = _isProfileSaving.asStateFlow()

  private val _updateState = MutableStateFlow(UpdateDialogUiState())
  val updateState: StateFlow<UpdateDialogUiState> = _updateState.asStateFlow()

  private val _availableUpdateBanner = MutableStateFlow<GitHubReleaseInfo?>(null)
  val availableUpdateBanner: StateFlow<GitHubReleaseInfo?> = _availableUpdateBanner.asStateFlow()

  private val _updateLaunchActions = MutableSharedFlow<UpdateLaunchAction>(extraBufferCapacity = 8)
  val updateLaunchActions: SharedFlow<UpdateLaunchAction> = _updateLaunchActions.asSharedFlow()

  private val promptedTagsInSession = mutableSetOf<String>()
  private var lastUpdateCheckTimeMs: Long = 0L
  private var wasOnline: Boolean = networkMonitor.isCurrentlyOnline()

  init {
    observePackageInstallEvents()
    checkForUpdatesSilently(allowAutoPrompt = true, force = true)
    observeConnectivityRestoration()
  }

  private fun str(resId: Int, vararg args: Any): String =
    LanguageManager.getString(appCtx, resId, *args)

  fun setAppLanguage(language: AppLanguage) {
    if (_appLanguage.value == language) return
    LanguageManager.saveLanguage(appCtx, language)
    _appLanguage.value = language
  }

  private fun observePackageInstallEvents() {
    viewModelScope.launch {
      PackageUpdateResultBus.events.collect { event ->
        handlePackageInstallEvent(event)
      }
    }
  }

  private fun handlePackageInstallEvent(event: PackageInstallEvent) {
    val current = _updateState.value
    when (event) {
      is PackageInstallEvent.PendingUserAction -> {
        val intentToLaunch =
          event.confirmIntent
            ?: current.verifiedApk?.let { updateRepository.createInstallIntent(it.apkFile) }
        _updateState.value =
          current.copy(
            stage = UpdateProgressStage.REQUIRES_SYSTEM_CONFIRMATION,
            statusDetail = str(R.string.update_stage_requires_confirmation),
            downloadError = null,
            canRetry = true,
            activeSessionId = event.sessionId,
          )
        if (intentToLaunch != null) {
          _updateLaunchActions.tryEmit(UpdateLaunchAction.LaunchIntent(intentToLaunch))
        }
      }
      is PackageInstallEvent.Succeeded -> {
        _updateState.value =
          current.copy(
            isDownloading = false,
            stage = UpdateProgressStage.COMPLETED,
            statusDetail = str(R.string.update_stage_completed),
            downloadError = null,
            verifiedApk = null,
            canRetry = false,
            activeSessionId = null,
          )
        _availableUpdateBanner.value = null
      }
      is PackageInstallEvent.Cancelled -> {
        val cancelMsg = event.message?.takeIf { it.isNotBlank() } ?: str(R.string.update_user_cancelled_notice)
        _updateState.value =
          current.copy(
            isDownloading = false,
            stage = UpdateProgressStage.FAILED,
            statusDetail = str(R.string.update_user_cancelled_notice),
            downloadError = cancelMsg,
            canRetry = true,
            activeSessionId = null,
          )
      }
      is PackageInstallEvent.Failed -> {
        val readyApk = current.verifiedApk
        if (event.canFallbackToViewer && readyApk != null && readyApk.apkFile.exists()) {
          _updateState.value =
            current.copy(
              isDownloading = false,
              stage = UpdateProgressStage.REQUIRES_SYSTEM_CONFIRMATION,
              statusDetail = str(R.string.update_fallback_viewer_notice),
              downloadError = null,
              canRetry = true,
              activeSessionId = null,
            )
          _updateLaunchActions.tryEmit(
            UpdateLaunchAction.LaunchIntent(updateRepository.createInstallIntent(readyApk.apkFile))
          )
        } else {
          val failMsg = event.message?.takeIf { it.isNotBlank() } ?: str(R.string.update_stage_failed)
          _updateState.value =
            current.copy(
              isDownloading = false,
              stage = UpdateProgressStage.FAILED,
              statusDetail = str(R.string.update_stage_failed),
              downloadError = failMsg,
              canRetry = true,
              activeSessionId = null,
            )
        }
      }
    }
  }

  private fun observeConnectivityRestoration() {
    viewModelScope.launch {
      networkMonitor.isOnline.drop(1).collect { onlineNow ->
        val restored = !wasOnline && onlineNow
        wasOnline = onlineNow
        if (restored) {
          checkForUpdatesSilently(allowAutoPrompt = true, force = true)
        }
      }
    }
  }

  fun onAppResumed() {
    viewModelScope.launch {
      authRepository.checkEmailVerifiedSilentlyOnResume()
    }
    checkForUpdatesSilently(allowAutoPrompt = true, force = false)
  }

  fun signInWithEmail(email: String, password: String) {
    if (_isAuthBusy.value) return
    viewModelScope.launch {
      _isAuthBusy.value = true
      _authFeedback.value = null
      val result = authRepository.signInWithEmail(email, password)
      _isAuthBusy.value = false
      result.onFailure { err ->
        _authFeedback.value =
          FeedbackBanner(err.message ?: str(R.string.error_login_failed), isError = true)
      }
    }
  }

  fun registerWithEmail(
    fullName: String,
    email: String,
    mobileNumber: String,
    password: String,
    confirmPassword: String,
  ) {
    if (_isAuthBusy.value) return
    viewModelScope.launch {
      _isAuthBusy.value = true
      _authFeedback.value = null
      val result =
        authRepository.registerWithEmail(
          fullName = fullName,
          email = email,
          mobileNumber = mobileNumber,
          password = password,
          confirmPassword = confirmPassword,
        )
      _isAuthBusy.value = false
      result.onFailure { err ->
        _authFeedback.value =
          FeedbackBanner(err.message ?: str(R.string.error_register_failed), isError = true)
      }
    }
  }

  fun signInWithGoogle(context: Context) {
    if (_isAuthBusy.value) return
    viewModelScope.launch {
      _isAuthBusy.value = true
      _authFeedback.value = null
      try {
        // Clear stale Credential Manager state on explicit sign-in switch for clean account picker
        GoogleSignInHelper.clearCredentialStateSafely(context)
        when (val credResult = GoogleSignInHelper.requestInteractiveGoogleIdToken(context)) {
          is GoogleCredentialFetchResult.Token -> {
            val authResult = authRepository.signInWithGoogleIdToken(credResult.idToken)
            authResult.onFailure { err ->
              _authFeedback.value =
                FeedbackBanner(
                  err.message ?: str(R.string.error_google_signin_failed),
                  isError = true,
                )
            }
          }
          is GoogleCredentialFetchResult.Cancelled -> Unit
          is GoogleCredentialFetchResult.Failed -> {
            _authFeedback.value = FeedbackBanner(credResult.message, isError = true)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } finally {
        _isAuthBusy.value = false
      }
    }
  }

  fun sendPasswordReset(email: String) {
    if (_isAuthBusy.value) return
    viewModelScope.launch {
      _isAuthBusy.value = true
      _authFeedback.value = null
      val cleanEmail = email.trim()
      val result = authRepository.sendPasswordReset(cleanEmail)
      _isAuthBusy.value = false
      result
        .onSuccess {
          _authFeedback.value =
            FeedbackBanner(str(R.string.forgot_password_sent, cleanEmail), isError = false)
        }
        .onFailure { err ->
          _authFeedback.value =
            FeedbackBanner(err.message ?: str(R.string.forgot_password_failed), isError = true)
        }
    }
  }

  fun checkEmailVerified() {
    if (_isAuthBusy.value) return
    viewModelScope.launch {
      _isAuthBusy.value = true
      val result = authRepository.refreshEmailVerification()
      _isAuthBusy.value = false
      result.onFailure { err ->
        _authFeedback.value =
          FeedbackBanner(err.message ?: str(R.string.verify_check_failed), isError = true)
      }
    }
  }

  fun resendVerificationEmail() {
    if (_isAuthBusy.value) return
    viewModelScope.launch {
      _isAuthBusy.value = true
      val result = authRepository.resendVerificationEmail()
      _isAuthBusy.value = false
      result.onFailure { err ->
        _authFeedback.value =
          FeedbackBanner(err.message ?: str(R.string.verify_resend_failed), isError = true)
      }
    }
  }

  fun updateOwnProfile(
    displayName: String,
    mobileNumber: String,
    directoryConsent: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    if (_isProfileSaving.value) return
    viewModelScope.launch {
      _isProfileSaving.value = true
      _profileFeedback.value = null
      val result =
        authRepository.updateOwnProfile(
          displayName = displayName,
          mobileNumber = mobileNumber,
          directoryConsent = directoryConsent,
        )
      _isProfileSaving.value = false
      result
        .onSuccess {
          _profileFeedback.value =
            FeedbackBanner(str(R.string.profile_updated_success), isError = false)
          onSuccess()
        }
        .onFailure { err ->
          _profileFeedback.value =
            FeedbackBanner(err.message ?: str(R.string.profile_save_failed), isError = true)
        }
    }
  }

  fun dismissMobilePrompt() {
    authRepository.dismissMobilePromptForSession()
  }

  fun clearAuthFeedback() {
    _authFeedback.value = null
  }

  fun clearProfileFeedback() {
    _profileFeedback.value = null
  }

  fun signOut(context: Context) {
    viewModelScope.launch {
      withContext(NonCancellable) {
        GoogleSignInHelper.clearCredentialStateSafely(context)
        authRepository.signOut()
        _authFeedback.value = null
        _profileFeedback.value = null
      }
    }
  }

  private fun checkForUpdatesSilently(allowAutoPrompt: Boolean, force: Boolean) {
    val now = System.currentTimeMillis()
    if (!force && !UpdatePromptPolicy.shouldRunThrottledCheck(lastUpdateCheckTimeMs, now)) {
      return
    }
    if (!networkMonitor.isCurrentlyOnline()) return
    lastUpdateCheckTimeMs = now

    viewModelScope.launch {
      val result = updateRepository.checkLatestRelease()
      when (result) {
        is UpdateCheckResult.UpdateAvailable -> {
          _availableUpdateBanner.value = result.release
          if (
            allowAutoPrompt &&
              !_updateState.value.isBusy &&
              UpdatePromptPolicy.shouldAutoShowPrompt(
                promptedTags = promptedTagsInSession,
                tagName = result.release.tagName,
                isDialogCurrentlyVisible = _updateState.value.isVisible,
              )
          ) {
            promptedTagsInSession.add(result.release.tagName)
            _updateState.value =
              UpdateDialogUiState(
                isVisible = true,
                isChecking = false,
                checkResult = result,
                stage = UpdateProgressStage.IDLE,
              )
          }
        }
        is UpdateCheckResult.UpToDate -> {
          _availableUpdateBanner.value = null
        }
        else -> Unit
      }
    }
  }

  fun openUpdateDialogAndCheck() {
    val current = _updateState.value
    if (current.isBusy || current.verifiedApk != null) {
      // Preserve ongoing/ready update state instead of starting a duplicate check/session
      _updateState.value = current.copy(isVisible = true)
      return
    }
    _updateState.value =
      UpdateDialogUiState(
        isVisible = true,
        isChecking = true,
        stage = UpdateProgressStage.CHECKING,
        statusDetail = str(R.string.update_stage_checking),
      )
    viewModelScope.launch {
      lastUpdateCheckTimeMs = System.currentTimeMillis()
      val result = updateRepository.checkLatestRelease()
      if (result is UpdateCheckResult.UpdateAvailable) {
        _availableUpdateBanner.value = result.release
        promptedTagsInSession.add(result.release.tagName)
      } else if (result is UpdateCheckResult.UpToDate) {
        _availableUpdateBanner.value = null
      }
      _updateState.value =
        _updateState.value.copy(
          isChecking = false,
          checkResult = result,
          stage =
            if (result is UpdateCheckResult.Error) UpdateProgressStage.FAILED
            else UpdateProgressStage.IDLE,
          statusDetail =
            if (result is UpdateCheckResult.Error) result.message else null,
          canRetry = result is UpdateCheckResult.Error,
        )
    }
  }

  fun dismissUpdateDialog() {
    val state = _updateState.value
    if (!state.isDownloading && !state.isVerificationInProgress && !state.isApplyingUpdate) {
      _updateState.value = state.copy(isVisible = false)
    }
  }

  fun downloadUpdate(release: GitHubReleaseInfo) {
    if (_updateState.value.isBusy) return
    viewModelScope.launch {
      _updateState.value =
        _updateState.value.copy(
          isDownloading = true,
          downloadProgress = 0f,
          downloadError = null,
          verifiedApk = null,
          stage = UpdateProgressStage.DOWNLOADING,
          statusDetail = str(R.string.update_stage_downloading, 0),
          canRetry = false,
          activeSessionId = null,
        )
      val result =
        updateRepository.downloadAndVerifyApk(
          release = release,
          onProgress = { progress ->
            val pct = (progress * 100).toInt().coerceIn(0, 100)
            _updateState.value =
              _updateState.value.copy(
                downloadProgress = progress,
                stage = UpdateProgressStage.DOWNLOADING,
                statusDetail = str(R.string.update_stage_downloading, pct),
              )
          },
          onVerifying = {
            _updateState.value =
              _updateState.value.copy(
                isDownloading = false,
                downloadProgress = 1f,
                stage = UpdateProgressStage.VERIFYING,
                statusDetail = str(R.string.update_stage_verifying),
              )
          },
        )
      when (result) {
        is ApkDownloadAndVerifyResult.ReadyToInstall -> {
          _updateState.value =
            _updateState.value.copy(
              isDownloading = false,
              downloadProgress = 1f,
              verifiedApk = result,
              downloadError = null,
            )
          startInstallForVerifiedApk(result, openSettingsIfMissing = false)
        }
        is ApkDownloadAndVerifyResult.Failed -> {
          _updateState.value =
            _updateState.value.copy(
              isDownloading = false,
              stage = UpdateProgressStage.FAILED,
              statusDetail = str(R.string.update_stage_failed),
              downloadError = result.message,
              canRetry = true,
              activeSessionId = null,
            )
        }
      }
    }
  }

  private fun startInstallForVerifiedApk(
    readyApk: ApkDownloadAndVerifyResult.ReadyToInstall,
    openSettingsIfMissing: Boolean,
  ) {
    val current = _updateState.value
    if (current.isApplyingUpdate) return

    when (val startResult = updateSessionGateway.startSelfUpdateSession(readyApk)) {
      is PackageInstallStartResult.SessionStarted -> {
        _updateState.value =
          _updateState.value.copy(
            stage = UpdateProgressStage.APPLYING_UPDATE,
            statusDetail = str(R.string.update_stage_applying),
            downloadError = null,
            canRetry = false,
            activeSessionId = startResult.sessionId,
          )
      }
      is PackageInstallStartResult.RequiresUnknownSourcesPermission -> {
        _updateState.value =
          _updateState.value.copy(
            stage = UpdateProgressStage.REQUIRES_SYSTEM_CONFIRMATION,
            statusDetail = str(R.string.update_permission_notice),
            downloadError = null,
            canRetry = true,
            activeSessionId = null,
          )
        if (openSettingsIfMissing) {
          _updateLaunchActions.tryEmit(
            UpdateLaunchAction.LaunchIntent(
              intent = createUnknownSourcesIntent(),
              isPermissionSettings = true,
            )
          )
        }
      }
      is PackageInstallStartResult.FallbackRequired -> {
        _updateState.value =
          _updateState.value.copy(
            stage = UpdateProgressStage.REQUIRES_SYSTEM_CONFIRMATION,
            statusDetail = startResult.reason,
            downloadError = null,
            canRetry = true,
            activeSessionId = null,
          )
        _updateLaunchActions.tryEmit(
          UpdateLaunchAction.LaunchIntent(
            intent = updateRepository.createInstallIntent(readyApk.apkFile),
            isPermissionSettings = false,
          )
        )
      }
      is PackageInstallStartResult.VerificationFailed -> {
        _updateState.value =
          _updateState.value.copy(
            stage = UpdateProgressStage.FAILED,
            verifiedApk = null,
            statusDetail = str(R.string.update_stage_failed),
            downloadError = startResult.message,
            canRetry = true,
            activeSessionId = null,
          )
      }
    }
  }

  fun installOrGrantUpdatePermission() {
    val ready = _updateState.value.verifiedApk ?: return
    startInstallForVerifiedApk(ready, openSettingsIfMissing = true)
  }

  fun retryUpdate() {
    val current = _updateState.value
    if (current.isBusy) return
    val readyApk = current.verifiedApk
    val availableRelease = (current.checkResult as? UpdateCheckResult.UpdateAvailable)?.release
    when {
      readyApk != null && readyApk.apkFile.exists() -> {
        startInstallForVerifiedApk(readyApk, openSettingsIfMissing = true)
      }
      availableRelease != null -> {
        downloadUpdate(availableRelease)
      }
      else -> {
        _updateState.value = current.copy(stage = UpdateProgressStage.IDLE, canRetry = false)
        openUpdateDialogAndCheck()
      }
    }
  }

  fun onUpdateIntentLaunchFailed(errorDetail: String?, isPermissionSettings: Boolean) {
    val base =
      str(
        if (isPermissionSettings) R.string.update_settings_open_failed
        else R.string.update_installer_open_failed
      )
    val msg = if (!errorDetail.isNullOrBlank()) "$base ($errorDetail)" else base
    _updateState.value =
      _updateState.value.copy(
        stage = UpdateProgressStage.FAILED,
        statusDetail = str(R.string.update_stage_failed),
        downloadError = msg,
        canRetry = true,
        activeSessionId = null,
      )
  }

  fun canInstallPackages(): Boolean = updateSessionGateway.canRequestPackageInstalls()

  fun createUnknownSourcesIntent(): Intent = updateRepository.createUnknownSourcesSettingsIntent()

  fun createInstallIntent(): Intent? {
    val file = _updateState.value.verifiedApk?.apkFile ?: return null
    return updateRepository.createInstallIntent(file)
  }
}
