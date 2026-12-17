package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.config.AppConfig
import com.example.config.AppLanguage
import com.example.config.LanguageManager
import com.example.data.AuthValidation
import com.example.data.GitHubReleaseInfo
import com.example.data.PhoneOtpCapability
import com.example.ui.components.Animated3DPoliceLogo
import com.example.ui.components.Festive2027GreetingPill
import com.example.ui.components.FestiveSnowfallOverlay
import com.example.ui.components.GoogleSignInCapsuleButton
import com.example.ui.components.NeoPillTextField
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.neoAtmosphericBackground
import com.example.ui.theme.neoSurface
import com.example.ui.viewmodel.FeedbackBanner

@Composable
fun LoginScreen(
  isOnline: Boolean,
  isLoading: Boolean,
  bannerMessage: String?,
  bannerIsError: Boolean = true,
  authFeedback: FeedbackBanner?,
  onSignInWithEmail: (email: String, password: String) -> Unit,
  onContinueWithGoogle: () -> Unit,
  onNavigateToRegister: () -> Unit,
  onSendPasswordReset: (email: String) -> Unit,
  onClearFeedback: () -> Unit,
  onCheckUpdates: () -> Unit,
  phoneOtpCapability: PhoneOtpCapability = PhoneOtpCapability(),
  isDarkTheme: Boolean = false,
  onToggleTheme: () -> Unit = {},
  currentLanguage: AppLanguage = AppLanguage.SINHALA,
  onToggleLanguage: () -> Unit = {},
  availableUpdateBanner: GitHubReleaseInfo? = null,
) {
  val context = LocalContext.current
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var showForgotDialog by rememberSaveable { mutableStateOf(false) }
  var showPhoneOtpDialog by rememberSaveable { mutableStateOf(false) }

  val neo = LocalNeoColors.current
  val effectiveBanner =
    authFeedback
      ?: bannerMessage?.takeIf { it.isNotBlank() }?.let { FeedbackBanner(it, isError = bannerIsError) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .neoAtmosphericBackground()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding(),
  ) {
    FestiveSnowfallOverlay()

    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top bar: optional update chip + language toggle + light/dark toggle
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (availableUpdateBanner != null) {
          Row(
            modifier =
              Modifier.neoSurface(shape = RoundedCornerShape(16.dp), elevation = 6.dp)
                .clickable { onCheckUpdates() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(StatusSuccess))
            Text(
              text = stringResource(R.string.update_banner_chip, availableUpdateBanner.versionName),
              style = MaterialTheme.typography.labelMedium,
              color = neo.accentPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        } else {
          Spacer(modifier = Modifier.width(8.dp))
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier =
              Modifier.heightIn(min = 48.dp)
                .neoSurface(shape = RoundedCornerShape(15.dp), elevation = 8.dp)
                .clickable { onToggleLanguage() }
                .padding(horizontal = 12.dp)
                .testTag("language_toggle_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Language,
              contentDescription = stringResource(R.string.language_switch_description),
              tint = neo.accentPrimary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text =
                if (currentLanguage == AppLanguage.SINHALA) stringResource(R.string.language_short_en)
                else stringResource(R.string.language_short_si),
              style = MaterialTheme.typography.labelLarge,
              color = neo.textPrimary,
              fontWeight = FontWeight.Bold,
            )
          }

          Box(
            modifier =
              Modifier.size(48.dp)
                .neoSurface(shape = RoundedCornerShape(15.dp), elevation = 8.dp)
                .clickable { onToggleTheme() }
                .testTag("theme_toggle_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
              contentDescription = stringResource(R.string.toggle_theme),
              tint = neo.textPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Animated3DPoliceLogo(
          contentDescription = stringResource(R.string.app_full_title),
          logoSize = 86.dp,
          showPedestal = true,
        )
        Festive2027GreetingPill()

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.title_login),
            style = MaterialTheme.typography.headlineMedium,
            color = neo.textPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(R.string.app_full_title),
            style = MaterialTheme.typography.bodyMedium,
            color = neo.textSecondary,
            letterSpacing = 0.3.sp,
            textAlign = TextAlign.Center,
          )
        }

        if (!isOnline) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .neoSurface(
                  shape = RoundedCornerShape(18.dp),
                  elevation = 4.dp,
                  containerColor = neo.statusWarningBg,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.WifiOff,
              contentDescription = stringResource(R.string.error_check_internet),
              tint = StatusWarning,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.error_check_internet),
              style = MaterialTheme.typography.bodyMedium,
              color = StatusWarning,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        if (effectiveBanner != null) {
          val bg = if (effectiveBanner.isError) neo.statusErrorBg else neo.statusSuccessBg
          val fg = if (effectiveBanner.isError) StatusError else StatusSuccess
          val icon = if (effectiveBanner.isError) Icons.Filled.Security else Icons.Filled.CheckCircle
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .neoSurface(
                  shape = RoundedCornerShape(18.dp),
                  elevation = 4.dp,
                  containerColor = bg,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("login_error_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = fg,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = effectiveBanner.message,
              style = MaterialTheme.typography.bodyMedium,
              color = fg,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // 1. Continue with Google (Credential Manager)
        GoogleSignInCapsuleButton(
          enabled = !isLoading,
          isLoading = false,
          onClick = {
            onClearFeedback()
            onContinueWithGoogle()
          },
        )

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = neo.hairline)
          Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelMedium,
            color = neo.textSecondary,
          )
          HorizontalDivider(modifier = Modifier.weight(1f), color = neo.hairline)
        }

        // 2. Sign in with Email & Password
        NeoPillTextField(
          value = email,
          onValueChange = {
            email = it
            onClearFeedback()
          },
          placeholder = stringResource(R.string.label_email),
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Person,
              contentDescription = null,
              tint = neo.textSecondary,
              modifier = Modifier.size(20.dp),
            )
          },
          enabled = !isLoading,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next,
            ),
          inputTestTag = "login_email_input",
          modifier = Modifier.fillMaxWidth(),
        )

        NeoPillTextField(
          value = password,
          onValueChange = {
            password = it
            onClearFeedback()
          },
          placeholder = stringResource(R.string.label_password),
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = neo.textSecondary,
              modifier = Modifier.size(20.dp),
            )
          },
          trailingIcon = {
            IconButton(
              onClick = { passwordVisible = !passwordVisible },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription =
                  if (passwordVisible) stringResource(R.string.hide_password)
                  else stringResource(R.string.show_password),
                tint = neo.textSecondary,
                modifier = Modifier.size(20.dp),
              )
            }
          },
          enabled = !isLoading,
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = ImeAction.Done,
            ),
          keyboardActions = KeyboardActions(onDone = { onSignInWithEmail(email, password) }),
          inputTestTag = "login_password_input",
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.action_forgot_password),
            style = MaterialTheme.typography.labelLarge,
            color = neo.accentPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !isLoading) { showForgotDialog = true }
                .padding(horizontal = 6.dp, vertical = 10.dp)
                .testTag("forgot_password_button"),
          )
          Text(
            text = stringResource(R.string.update_check_button),
            style = MaterialTheme.typography.labelLarge,
            color = neo.textSecondary,
            fontWeight = FontWeight.SemiBold,
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .clickable { onCheckUpdates() }
                .padding(horizontal = 6.dp, vertical = 10.dp)
                .testTag("login_update_button"),
          )
        }

        val buttonGradient =
          Brush.horizontalGradient(listOf(neo.headerGradientStart, neo.headerGradientEnd))
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(54.dp)
              .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(27.dp),
                ambientColor = neo.accentPrimary.copy(alpha = 0.55f),
                spotColor = neo.accentPrimary.copy(alpha = 0.55f),
              )
              .clip(RoundedCornerShape(27.dp))
              .background(
                brush = buttonGradient,
                alpha = if (isLoading) 0.75f else 1f,
              )
              .clickable(enabled = !isLoading) { onSignInWithEmail(email, password) }
              .padding(horizontal = 10.dp)
              .testTag("login_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
              text = stringResource(R.string.action_login),
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }

          Box(
            modifier =
              Modifier.align(Alignment.CenterEnd)
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        // 3. Create a New Account
        OutlinedButton(
          onClick = {
            onClearFeedback()
            onNavigateToRegister()
          },
          enabled = !isLoading,
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.2.dp, neo.accentPrimary.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("create_account_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.PersonAdd,
            contentDescription = null,
            tint = neo.accentPrimary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_create_account),
            color = neo.accentPrimary,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = neo.hairline)
          Text(
            text = stringResource(R.string.auth_brand_footer),
            style = MaterialTheme.typography.labelMedium,
            color = neo.textSecondary,
            letterSpacing = 1.6.sp,
          )
          HorizontalDivider(modifier = Modifier.weight(1f), color = neo.hairline)
        }

        Text(
          text = stringResource(R.string.auth_admin_only_note),
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier =
              Modifier.neoSurface(shape = RoundedCornerShape(18.dp), elevation = 4.dp)
                .clickable { onCheckUpdates() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.SystemUpdate,
              contentDescription = null,
              tint = neo.accentPrimary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "v${AppConfig.versionName} (${AppConfig.versionCode})",
              style = MaterialTheme.typography.labelMedium,
              color = neo.textSecondary,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Row(
            modifier =
              Modifier.neoSurface(shape = RoundedCornerShape(18.dp), elevation = 4.dp)
                .clickable { showPhoneOtpDialog = true }
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .testTag("phone_otp_info_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.PhoneAndroid,
              contentDescription = null,
              tint = neo.textSecondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.phone_otp_chip),
              style = MaterialTheme.typography.labelMedium,
              color = neo.textSecondary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }

  if (showForgotDialog) {
    ForgotPasswordDialog(
      initialEmail = email,
      onDismiss = { showForgotDialog = false },
      onSubmit = { targetEmail ->
        showForgotDialog = false
        onSendPasswordReset(targetEmail)
      },
    )
  }

  if (showPhoneOtpDialog) {
    AlertDialog(
      onDismissRequest = { showPhoneOtpDialog = false },
      containerColor = neo.neoCard,
      shape = RoundedCornerShape(22.dp),
      title = { Text(stringResource(R.string.phone_otp_dialog_title), color = neo.textPrimary) },
      text = {
        Text(
          text = phoneOtpCapability.localizedNotice(context),
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = { showPhoneOtpDialog = false },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.action_ok))
        }
      },
    )
  }
}

@Composable
private fun ForgotPasswordDialog(
  initialEmail: String,
  onDismiss: () -> Unit,
  onSubmit: (String) -> Unit,
) {
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  var resetEmail by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = neo.neoCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Text(
        text = stringResource(R.string.forgot_password_title),
        style = MaterialTheme.typography.titleLarge,
        color = neo.textPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.forgot_password_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textSecondary,
        )
        OutlinedTextField(
          value = resetEmail,
          onValueChange = {
            resetEmail = it
            localError = null
          },
          label = { Text(stringResource(R.string.label_email)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = neo.neoWell,
              unfocusedContainerColor = neo.neoWell,
              focusedBorderColor = neo.accentPrimary,
              unfocusedBorderColor = neo.hairline,
            ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
          modifier = Modifier.fillMaxWidth().testTag("forgot_password_email_input"),
        )
        if (!localError.isNullOrBlank()) {
          Text(
            text = localError!!,
            style = MaterialTheme.typography.bodyMedium,
            color = StatusError,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val err = AuthValidation.validateEmailError(resetEmail)
          if (err != null) {
            localError = LanguageManager.getString(context, err.resId)
          } else {
            onSubmit(resetEmail.trim())
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = neo.accentPrimary),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag("forgot_password_submit_button"),
      ) {
        Text(stringResource(R.string.action_send))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}
