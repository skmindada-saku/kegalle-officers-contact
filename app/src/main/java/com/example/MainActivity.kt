package com.example

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.config.FirebaseBackendState
import com.example.config.FirebaseClientProvider
import com.example.data.AuthRepository
import com.example.data.ContactsRepository
import com.example.data.GitHubUpdateRepository
import com.example.data.NetworkMonitor
import com.example.model.AuthState
import com.example.model.ContactsUiState
import com.example.ui.components.Animated3DPoliceLogo
import com.example.ui.screens.AdminDashboardDialog
import com.example.ui.screens.ContactFormDialog
import com.example.ui.screens.ContactsDirectoryScreen
import com.example.ui.screens.CsvImportScreen
import com.example.ui.screens.EmailVerificationScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProfileDialog
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SetupRequiredScreen
import com.example.ui.screens.UpdateDialog
import com.example.ui.theme.KegalleContactsTheme
import com.example.ui.theme.PoliceRoyalBlue
import com.example.ui.theme.neoAtmosphericBackground
import com.example.ui.viewmodel.ContactsViewModel
import com.example.ui.viewmodel.MainViewModel

private const val PREFS_NAME = "kegalle_ui_prefs"
private const val KEY_DARK_THEME = "dark_theme"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val appContext = applicationContext
    val networkMonitor = NetworkMonitor(appContext)
    val backendState = FirebaseClientProvider.getOrInitialize(appContext)
    val authRepository = AuthRepository(appContext, backendState, networkMonitor)
    val updateRepository = GitHubUpdateRepository(appContext, networkMonitor)
    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    setContent {
      var isDarkTheme by rememberSaveable {
        mutableStateOf(prefs.getBoolean(KEY_DARK_THEME, false))
      }
      val toggleTheme: () -> Unit = {
        val next = !isDarkTheme
        isDarkTheme = next
        prefs.edit().putBoolean(KEY_DARK_THEME, next).apply()
      }

      KegalleContactsTheme(darkTheme = isDarkTheme) {
        KegalleContactsRoot(
          backendState = backendState,
          networkMonitor = networkMonitor,
          authRepository = authRepository,
          updateRepository = updateRepository,
          isDarkTheme = isDarkTheme,
          onToggleTheme = toggleTheme,
        )
      }
    }
  }
}

@Composable
private fun KegalleContactsRoot(
  backendState: FirebaseBackendState,
  networkMonitor: NetworkMonitor,
  authRepository: AuthRepository,
  updateRepository: GitHubUpdateRepository,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
) {
  val context = LocalContext.current
  val mainViewModel: MainViewModel =
    viewModel(
      factory =
        viewModelFactory {
          initializer { MainViewModel(authRepository, networkMonitor, updateRepository) }
        }
    )

  val authState by mainViewModel.authState.collectAsStateWithLifecycle()
  val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
  val isAuthBusy by mainViewModel.isAuthBusy.collectAsStateWithLifecycle()
  val authFeedback by mainViewModel.authFeedback.collectAsStateWithLifecycle()
  val profileFeedback by mainViewModel.profileFeedback.collectAsStateWithLifecycle()
  val isProfileSaving by mainViewModel.isProfileSaving.collectAsStateWithLifecycle()
  val updateState by mainViewModel.updateState.collectAsStateWithLifecycle()
  val availableUpdateBanner by mainViewModel.availableUpdateBanner.collectAsStateWithLifecycle()

  var showingRegisterScreen by rememberSaveable { mutableStateOf(false) }

  when (val state = authState) {
    is AuthState.SetupRequired -> {
      SetupRequiredScreen(
        missingKeys = state.missingKeys,
        detail = state.detail,
        onCheckUpdates = { mainViewModel.openUpdateDialogAndCheck() },
      )
    }
    is AuthState.CheckingSession -> {
      Box(
        modifier = Modifier.fillMaxSize().neoAtmosphericBackground(),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          Animated3DPoliceLogo(
            contentDescription = stringResource(R.string.app_full_title),
            logoSize = 112.dp,
            showPedestal = true,
          )
          CircularProgressIndicator(
            color = PoliceRoyalBlue,
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.5.dp,
          )
        }
      }
    }
    is AuthState.Unauthenticated -> {
      if (showingRegisterScreen) {
        RegisterScreen(
          isOnline = isOnline,
          isLoading = isAuthBusy,
          serverError = if (authFeedback?.isError == true) authFeedback?.message else null,
          onClearError = mainViewModel::clearAuthFeedback,
          onRegister = { name, email, mobile, pass, confirm ->
            mainViewModel.registerWithEmail(name, email, mobile, pass, confirm)
          },
          onBackToLogin = {
            mainViewModel.clearAuthFeedback()
            showingRegisterScreen = false
          },
        )
      } else {
        LoginScreen(
          isOnline = isOnline,
          isLoading = isAuthBusy,
          bannerMessage = state.message,
          bannerIsError = state.isError,
          authFeedback = authFeedback,
          onSignInWithEmail = { email, password ->
            mainViewModel.signInWithEmail(email, password)
          },
          onContinueWithGoogle = { mainViewModel.signInWithGoogle(context) },
          onNavigateToRegister = {
            mainViewModel.clearAuthFeedback()
            showingRegisterScreen = true
          },
          onSendPasswordReset = { email -> mainViewModel.sendPasswordReset(email) },
          onClearFeedback = mainViewModel::clearAuthFeedback,
          onCheckUpdates = { mainViewModel.openUpdateDialogAndCheck() },
          phoneOtpCapability = mainViewModel.phoneOtpCapability,
          isDarkTheme = isDarkTheme,
          onToggleTheme = onToggleTheme,
          availableUpdateBanner = availableUpdateBanner,
        )
      }
    }
    is AuthState.EmailVerificationPending -> {
      LaunchedEffect(state.uid) { showingRegisterScreen = false }
      EmailVerificationScreen(
        email = state.email,
        displayName = state.displayName,
        statusMessage = authFeedback?.message ?: state.statusMessage,
        isError = if (authFeedback != null) authFeedback!!.isError else state.isError,
        isBusy = isAuthBusy,
        onCheckVerified = mainViewModel::checkEmailVerified,
        onResendEmail = mainViewModel::resendVerificationEmail,
        onSignOut = { mainViewModel.signOut(context) },
      )
    }
    is AuthState.Authenticated -> {
      LaunchedEffect(state.uid) { showingRegisterScreen = false }
      val readyBackend = backendState as FirebaseBackendState.Ready
      key(state.uid) {
        val contactsRepository =
          remember(state.uid) { ContactsRepository(readyBackend.firestore, networkMonitor) }
        val contactsViewModel: ContactsViewModel =
          viewModel(
            key = state.uid,
            factory =
              viewModelFactory {
                initializer {
                  ContactsViewModel(state.uid, contactsRepository, networkMonitor, context.applicationContext)
                }
              },
          )

        val contactsState by contactsViewModel.contactsState.collectAsStateWithLifecycle()
        val filteredContacts by contactsViewModel.filteredContacts.collectAsStateWithLifecycle()
        val searchQuery by contactsViewModel.searchQuery.collectAsStateWithLifecycle()
        val formState by contactsViewModel.formState.collectAsStateWithLifecycle()
        val csvParseResult by contactsViewModel.csvParseResult.collectAsStateWithLifecycle()
        val isParsingCsv by contactsViewModel.isParsingCsv.collectAsStateWithLifecycle()
        val csvImportProgress by contactsViewModel.csvImportProgress.collectAsStateWithLifecycle()
        val actionMessage by contactsViewModel.actionMessage.collectAsStateWithLifecycle()
        val registeredUsersCount by contactsViewModel.registeredUsersCount.collectAsStateWithLifecycle()
        val lastCsvImportSummary by contactsViewModel.lastCsvImportSummary.collectAsStateWithLifecycle()

        var showingCsvImport by rememberSaveable(state.uid) { mutableStateOf(false) }
        var showingProfileDialog by rememberSaveable(state.uid) { mutableStateOf(false) }
        var showingAdminDashboard by rememberSaveable(state.uid) { mutableStateOf(false) }

        // Immediately enforce admin UI teardown if admin privilege is revoked in real time
        LaunchedEffect(state.isAdmin) {
          if (!state.isAdmin) {
            showingCsvImport = false
            showingAdminDashboard = false
            contactsViewModel.dismissContactForm()
          } else {
            contactsViewModel.refreshAdminStats(true)
          }
        }

        if (showingCsvImport && state.isAdmin) {
          CsvImportScreen(
            isOnline = isOnline,
            isParsing = isParsingCsv,
            parseResult = csvParseResult,
            importProgress = csvImportProgress,
            onSelectCsvUri = { uri ->
              contactsViewModel.parseCsvFromUri(context.contentResolver, uri)
            },
            onConfirmImport = { summary -> contactsViewModel.startCsvImport(state.isAdmin, summary) },
            onRetryFailedBatches = { contactsViewModel.retryFailedCsvBatches(state.isAdmin) },
            onBack = {
              contactsViewModel.resetCsvState()
              showingCsvImport = false
            },
          )
        } else {
          ContactsDirectoryScreen(
            userEmail = state.email,
            userDisplayName = state.displayName,
            userRole = state.role,
            needsMobilePrompt = state.needsMobilePrompt,
            contactsState = contactsState,
            filteredContacts = filteredContacts,
            searchQuery = searchQuery,
            actionMessage = actionMessage,
            availableUpdateBanner = availableUpdateBanner,
            onSearchQueryChange = contactsViewModel::updateSearchQuery,
            onAddContactClick = { contactsViewModel.openAddContact(state.isAdmin) },
            onEditContactClick = { contact ->
              contactsViewModel.openEditContact(state.isAdmin, contact)
            },
            onOpenCsvImport = {
              if (state.isAdmin) {
                contactsViewModel.resetCsvState()
                showingCsvImport = true
              }
            },
            onOpenProfile = {
              mainViewModel.clearProfileFeedback()
              showingProfileDialog = true
            },
            onDismissMobilePrompt = mainViewModel::dismissMobilePrompt,
            onOpenAdminPanel = {
              if (state.isAdmin) {
                contactsViewModel.refreshAdminStats(true)
                showingAdminDashboard = true
              }
            },
            onCheckUpdates = { mainViewModel.openUpdateDialogAndCheck() },
            onLogout = { mainViewModel.signOut(context) },
            onClearActionMessage = contactsViewModel::clearActionMessage,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
          )
        }

        if (state.isAdmin) {
          ContactFormDialog(
            state = formState,
            onDismiss = contactsViewModel::dismissContactForm,
            onSave = { name, mobile -> contactsViewModel.saveContact(state.isAdmin, name, mobile) },
          )
        }

        if (showingProfileDialog) {
          ProfileDialog(
            uid = state.uid,
            email = state.email,
            displayName = state.displayName,
            mobileNumber = state.mobileNumber,
            role = state.role,
            providerType = state.providerType,
            isSaving = isProfileSaving,
            feedback = profileFeedback,
            onDismiss = {
              mainViewModel.clearProfileFeedback()
              showingProfileDialog = false
            },
            onSave = { name, mobile ->
              mainViewModel.updateOwnProfile(name, mobile) {
                showingProfileDialog = false
              }
            },
          )
        }

        if (showingAdminDashboard && state.isAdmin) {
          val totalOfficers = (contactsState as? ContactsUiState.Ready)?.contacts?.size ?: 0
          AdminDashboardDialog(
            totalOfficersCount = totalOfficers,
            registeredUsersCount = registeredUsersCount,
            lastCsvImportSummary = lastCsvImportSummary,
            latestReleaseBanner = availableUpdateBanner,
            onAddContact = { contactsViewModel.openAddContact(true) },
            onOpenCsvImport = {
              contactsViewModel.resetCsvState()
              showingCsvImport = true
            },
            onCheckReleases = { mainViewModel.openUpdateDialogAndCheck() },
            onDismiss = { showingAdminDashboard = false },
          )
        }
      }
    }
  }

  UpdateDialog(
    state = updateState,
    onDismiss = mainViewModel::dismissUpdateDialog,
    onDownload = mainViewModel::downloadUpdate,
    canInstallPackages = mainViewModel::canInstallPackages,
    onOpenUnknownSources = {
      try {
        context.startActivity(mainViewModel.createUnknownSourcesIntent())
      } catch (_: Exception) {
        Toast.makeText(context, "Settings විවෘත කිරීමට නොහැකි විය.", Toast.LENGTH_SHORT).show()
      }
    },
    onInstallVerifiedApk = {
      val intent = mainViewModel.createInstallIntent()
      if (intent != null) {
        try {
          context.startActivity(intent)
        } catch (e: Exception) {
          Toast.makeText(
              context,
              "ස්ථාපකය විවෘත කිරීමට නොහැකි විය: ${e.localizedMessage ?: ""}",
              Toast.LENGTH_LONG,
            )
            .show()
        }
      }
    },
  )
}
