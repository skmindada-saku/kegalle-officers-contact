package com.example

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.config.AppLanguage
import com.example.config.FirebaseBackendState
import com.example.config.FirebaseClientProvider
import com.example.config.LanguageManager
import com.example.data.AuthRepository
import com.example.data.ContactsRepository
import com.example.data.GitHubUpdateRepository
import com.example.data.NetworkMonitor
import com.example.data.PublicDirectoryRepository
import com.example.model.AuthState
import com.example.model.ContactsUiState
import com.example.ui.components.Animated3DPoliceLogo
import com.example.ui.components.Festive2027GreetingPill
import com.example.ui.components.FestiveSnowfallOverlay
import com.example.ui.screens.AdminDashboardDialog
import com.example.ui.screens.ContactFormDialog
import com.example.ui.screens.ContactsDirectoryScreen
import com.example.ui.screens.CsvImportScreen
import com.example.ui.screens.EmailVerificationScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProfileDialog
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.RegisteredUsersScreen
import com.example.ui.screens.SetupRequiredScreen
import com.example.ui.screens.UpdateDialog
import com.example.ui.theme.KegalleContactsTheme
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.neoAtmosphericBackground
import com.example.ui.viewmodel.ContactsViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.RegisteredUsersViewModel
import com.example.ui.viewmodel.UpdateLaunchAction

private const val PREFS_NAME = "kegalle_ui_prefs"
private const val KEY_DARK_THEME = "dark_theme"

class MainActivity : ComponentActivity() {
  override fun attachBaseContext(newBase: Context) {
    val saved = LanguageManager.getSavedLanguage(newBase)
    super.attachBaseContext(LanguageManager.wrapActivityContext(newBase, saved))
  }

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

      val mainViewModel: MainViewModel =
        viewModel(
          factory =
            viewModelFactory {
              initializer {
                MainViewModel(appContext, authRepository, networkMonitor, updateRepository)
              }
            }
        )
      val appLanguage by mainViewModel.appLanguage.collectAsStateWithLifecycle()
      val toggleLanguage: () -> Unit = {
        val nextLang =
          if (appLanguage == AppLanguage.SINHALA) AppLanguage.ENGLISH else AppLanguage.SINHALA
        mainViewModel.setAppLanguage(nextLang)
      }

      // Dynamically apply locale resources without app restart while preserving Activity unwrapping.
      key(appLanguage) {
        val localizedActivityContext =
          remember(this@MainActivity, appLanguage) {
            LanguageManager.wrapActivityContext(this@MainActivity, appLanguage)
          }
        CompositionLocalProvider(
          LocalContext provides localizedActivityContext,
          LocalConfiguration provides localizedActivityContext.resources.configuration,
        ) {
          KegalleContactsTheme(darkTheme = isDarkTheme) {
            KegalleContactsRoot(
              mainViewModel = mainViewModel,
              backendState = backendState,
              networkMonitor = networkMonitor,
              isDarkTheme = isDarkTheme,
              onToggleTheme = toggleTheme,
              currentLanguage = appLanguage,
              onSelectLanguage = mainViewModel::setAppLanguage,
              onToggleLanguage = toggleLanguage,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun KegalleContactsRoot(
  mainViewModel: MainViewModel,
  backendState: FirebaseBackendState,
  networkMonitor: NetworkMonitor,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  currentLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  onToggleLanguage: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        mainViewModel.onAppResumed()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val authState by mainViewModel.authState.collectAsStateWithLifecycle()
  val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
  val isAuthBusy by mainViewModel.isAuthBusy.collectAsStateWithLifecycle()
  val authFeedback by mainViewModel.authFeedback.collectAsStateWithLifecycle()
  val profileFeedback by mainViewModel.profileFeedback.collectAsStateWithLifecycle()
  val isProfileSaving by mainViewModel.isProfileSaving.collectAsStateWithLifecycle()
  val updateState by mainViewModel.updateState.collectAsStateWithLifecycle()
  val availableUpdateBanner by mainViewModel.availableUpdateBanner.collectAsStateWithLifecycle()

  var showingRegisterScreen by rememberSaveable { mutableStateOf(false) }
  var showLaunchSplash by rememberSaveable { mutableStateOf(true) }

  LaunchedEffect(Unit) {
    delay(750L)
    showLaunchSplash = false
  }

  LaunchedEffect(mainViewModel) {
    mainViewModel.updateLaunchActions.collect { action ->
      when (action) {
        is UpdateLaunchAction.LaunchIntent -> {
          try {
            context.startActivity(action.intent)
          } catch (e: Exception) {
            mainViewModel.onUpdateIntentLaunchFailed(
              errorDetail = e.localizedMessage,
              isPermissionSettings = action.isPermissionSettings,
            )
            val errRes =
              if (action.isPermissionSettings) R.string.update_settings_open_failed
              else R.string.update_installer_open_failed
            Toast.makeText(
                context,
                LanguageManager.getString(context, errRes),
                Toast.LENGTH_LONG,
              )
              .show()
          }
        }
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
  when (val state = authState) {
    is AuthState.SetupRequired -> {
      SetupRequiredScreen(
        missingKeys = state.missingKeys,
        detail = state.detail,
        onCheckUpdates = { mainViewModel.openUpdateDialogAndCheck() },
      )
    }
    is AuthState.CheckingSession -> {
      KegalleSplashScreen()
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
          currentLanguage = currentLanguage,
          onToggleLanguage = onToggleLanguage,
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
          remember(state.uid) {
            ContactsRepository(readyBackend.firestore, networkMonitor, context.applicationContext)
          }
        val publicDirectoryRepository =
          remember(state.uid) { PublicDirectoryRepository(readyBackend.firestore) }

        val contactsViewModel: ContactsViewModel =
          viewModel(
            key = "contacts_${state.uid}",
            factory =
              viewModelFactory {
                initializer {
                  ContactsViewModel(state.uid, contactsRepository, networkMonitor, context.applicationContext)
                }
              },
          )

        val registeredUsersViewModel: RegisteredUsersViewModel =
          viewModel(
            key = "users_${state.uid}",
            factory =
              viewModelFactory {
                initializer {
                  RegisteredUsersViewModel(
                    state.uid,
                    publicDirectoryRepository,
                    context.applicationContext,
                  )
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

        val publicUsersUiState by registeredUsersViewModel.uiState.collectAsStateWithLifecycle()
        val filteredPublicUsers by registeredUsersViewModel.filteredUsers.collectAsStateWithLifecycle()
        val publicUsersQuery by registeredUsersViewModel.searchQuery.collectAsStateWithLifecycle()

        var showingCsvImport by rememberSaveable(state.uid) { mutableStateOf(false) }
        var showingRegisteredUsers by rememberSaveable(state.uid) { mutableStateOf(false) }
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
        } else if (showingRegisteredUsers) {
          RegisteredUsersScreen(
            uiState = publicUsersUiState,
            filteredUsers = filteredPublicUsers,
            searchQuery = publicUsersQuery,
            onSearchQueryChange = registeredUsersViewModel::updateSearchQuery,
            onOpenProfileSettings = {
              mainViewModel.clearProfileFeedback()
              showingProfileDialog = true
            },
            onBack = { showingRegisteredUsers = false },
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
            onOpenRegisteredUsers = { showingRegisteredUsers = true },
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
            currentLanguage = currentLanguage,
            onToggleLanguage = onToggleLanguage,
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
            directoryConsent = state.directoryConsent,
            isProfileOfflineCached = state.isProfileOfflineCached,
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            isSaving = isProfileSaving,
            feedback = profileFeedback,
            onDismiss = {
              mainViewModel.clearProfileFeedback()
              showingProfileDialog = false
            },
            onSave = { name, mobile, consent ->
              mainViewModel.updateOwnProfile(name, mobile, consent) {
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

  AnimatedVisibility(
    visible = showLaunchSplash && authState !is AuthState.CheckingSession && authState !is AuthState.SetupRequired,
    enter = fadeIn(),
    exit = fadeOut(),
  ) {
    KegalleSplashScreen()
  }

  UpdateDialog(
    state = updateState,
    onDismiss = mainViewModel::dismissUpdateDialog,
    onDownload = mainViewModel::downloadUpdate,
    canInstallPackages = mainViewModel::canInstallPackages,
    onOpenUnknownSources = {
      try {
        context.startActivity(mainViewModel.createUnknownSourcesIntent())
      } catch (e: Exception) {
        mainViewModel.onUpdateIntentLaunchFailed(e.localizedMessage, isPermissionSettings = true)
        Toast.makeText(
            context,
            LanguageManager.getString(context, R.string.update_settings_open_failed),
            Toast.LENGTH_SHORT,
          )
          .show()
      }
    },
    onInstallVerifiedApk = mainViewModel::installOrGrantUpdatePermission,
    onRetry = mainViewModel::retryUpdate,
  )
  }
}

@Composable
fun KegalleSplashScreen() {
  val neo = LocalNeoColors.current
  Box(
    modifier = Modifier.fillMaxSize().neoAtmosphericBackground().testTag("app_splash_screen"),
    contentAlignment = Alignment.Center,
  ) {
    FestiveSnowfallOverlay()

    Column(
      modifier = Modifier.padding(horizontal = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Animated3DPoliceLogo(
        contentDescription = stringResource(R.string.app_full_title),
        logoSize = 118.dp,
        showPedestal = true,
      )
      Festive2027GreetingPill()
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = stringResource(R.string.app_full_title),
        style = MaterialTheme.typography.titleLarge,
        color = neo.textPrimary,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(R.string.splash_tagline),
        style = MaterialTheme.typography.bodyMedium,
        color = neo.textSecondary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      CircularProgressIndicator(
        color = neo.accentPrimary,
        modifier = Modifier.size(26.dp),
        strokeWidth = 2.5.dp,
      )
    }
  }
}
