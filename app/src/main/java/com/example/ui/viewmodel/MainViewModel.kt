package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApkDownloadAndVerifyResult
import com.example.data.AuthRepository
import com.example.data.DefaultPhoneAuthGateway
import com.example.data.GitHubReleaseInfo
import com.example.data.GitHubUpdateRepository
import com.example.data.GoogleCredentialFetchResult
import com.example.data.GoogleSignInHelper
import com.example.data.NetworkMonitor
import com.example.data.PhoneOtpCapability
import com.example.data.UpdateCheckResult
import com.example.model.AuthState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UpdateDialogUiState(
  val isVisible: Boolean = false,
  val isChecking: Boolean = false,
  val checkResult: UpdateCheckResult? = null,
  val isDownloading: Boolean = false,
  val downloadProgress: Float = 0f,
  val downloadError: String? = null,
  val verifiedApk: ApkDownloadAndVerifyResult.ReadyToInstall? = null,
)

data class FeedbackBanner(
  val message: String,
  val isError: Boolean,
)

class MainViewModel(
  private val authRepository: AuthRepository,
  private val networkMonitor: NetworkMonitor,
  private val updateRepository: GitHubUpdateRepository,
) : ViewModel() {

  val authState: StateFlow<AuthState> = authRepository.authState
  val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
  val phoneOtpCapability: PhoneOtpCapability = DefaultPhoneAuthGateway().capability()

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

  init {
    checkForUpdatesSilently()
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
          FeedbackBanner(err.message ?: "පිවිසීම අසාර්ථක විය.", isError = true)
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
          FeedbackBanner(err.message ?: "ගිණුම නිර්මාණය කිරීම අසාර්ථක විය.", isError = true)
      }
    }
  }

  fun signInWithGoogle(context: Context) {
    if (_isAuthBusy.value) return
    viewModelScope.launch {
      _isAuthBusy.value = true
      _authFeedback.value = null
      try {
        when (val credResult = GoogleSignInHelper.requestInteractiveGoogleIdToken(context)) {
          is GoogleCredentialFetchResult.Token -> {
            val authResult = authRepository.signInWithGoogleIdToken(credResult.idToken)
            authResult.onFailure { err ->
              _authFeedback.value =
                FeedbackBanner(err.message ?: "Google පිවිසුම අසාර්ථක විය.", isError = true)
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
      val result = authRepository.sendPasswordReset(email)
      _isAuthBusy.value = false
      result
        .onSuccess {
          _authFeedback.value =
            FeedbackBanner(
              "මුරපදය නැවත සැකසීමේ (Password Reset) සබැඳිය ${email.trim()} වෙත යවා ඇත.",
              isError = false,
            )
        }
        .onFailure { err ->
          _authFeedback.value =
            FeedbackBanner(err.message ?: "Password Reset Email යැවීම අසාර්ථක විය.", isError = true)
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
          FeedbackBanner(err.message ?: "සත්‍යාපන තත්ත්වය පරීක්ෂා කිරීම අසාර්ථක විය.", isError = true)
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
          FeedbackBanner(err.message ?: "සත්‍යාපන Email නැවත යැවීම අසාර්ථක විය.", isError = true)
      }
    }
  }

  fun updateOwnProfile(displayName: String, mobileNumber: String, onSuccess: () -> Unit = {}) {
    if (_isProfileSaving.value) return
    viewModelScope.launch {
      _isProfileSaving.value = true
      _profileFeedback.value = null
      val result = authRepository.updateOwnProfile(displayName, mobileNumber)
      _isProfileSaving.value = false
      result
        .onSuccess {
          _profileFeedback.value =
            FeedbackBanner("ඔබගේ පැතිකඩ (Profile) සාර්ථකව යාවත්කාලීන කරන ලදී.", isError = false)
          onSuccess()
        }
        .onFailure { err ->
          _profileFeedback.value =
            FeedbackBanner(err.message ?: "පැතිකඩ සුරැකීම අසාර්ථක විය.", isError = true)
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

  private fun checkForUpdatesSilently() {
    viewModelScope.launch {
      val result = updateRepository.checkLatestRelease()
      if (result is UpdateCheckResult.UpdateAvailable) {
        _availableUpdateBanner.value = result.release
      }
    }
  }

  fun openUpdateDialogAndCheck() {
    _updateState.value =
      UpdateDialogUiState(
        isVisible = true,
        isChecking = true,
      )
    viewModelScope.launch {
      val result = updateRepository.checkLatestRelease()
      if (result is UpdateCheckResult.UpdateAvailable) {
        _availableUpdateBanner.value = result.release
      } else if (result is UpdateCheckResult.UpToDate) {
        _availableUpdateBanner.value = null
      }
      _updateState.value =
        _updateState.value.copy(
          isChecking = false,
          checkResult = result,
        )
    }
  }

  fun dismissUpdateDialog() {
    if (!_updateState.value.isDownloading) {
      _updateState.value = _updateState.value.copy(isVisible = false)
    }
  }

  fun downloadUpdate(release: GitHubReleaseInfo) {
    if (_updateState.value.isDownloading) return
    viewModelScope.launch {
      _updateState.value =
        _updateState.value.copy(
          isDownloading = true,
          downloadProgress = 0f,
          downloadError = null,
          verifiedApk = null,
        )
      val result =
        updateRepository.downloadAndVerifyApk(release) { progress ->
          _updateState.value = _updateState.value.copy(downloadProgress = progress)
        }
      when (result) {
        is ApkDownloadAndVerifyResult.ReadyToInstall -> {
          _updateState.value =
            _updateState.value.copy(
              isDownloading = false,
              downloadProgress = 1f,
              verifiedApk = result,
            )
        }
        is ApkDownloadAndVerifyResult.Failed -> {
          _updateState.value =
            _updateState.value.copy(
              isDownloading = false,
              downloadError = result.message,
            )
        }
      }
    }
  }

  fun canInstallPackages(): Boolean = updateRepository.canInstallPackages()

  fun createUnknownSourcesIntent(): Intent = updateRepository.createUnknownSourcesSettingsIntent()

  fun createInstallIntent(): Intent? {
    val file = _updateState.value.verifiedApk?.apkFile ?: return null
    return updateRepository.createInstallIntent(file)
  }
}
