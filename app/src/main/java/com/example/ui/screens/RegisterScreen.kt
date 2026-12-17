package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.R
import com.example.config.LanguageManager
import com.example.data.AuthValidation
import com.example.ui.components.Animated3DPoliceLogo
import com.example.ui.components.Festive2027GreetingPill
import com.example.ui.components.FestiveSnowfallOverlay
import com.example.ui.components.NeoPillTextField
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.neoAtmosphericBackground
import com.example.ui.theme.neoSurface

@Composable
fun RegisterScreen(
  isOnline: Boolean,
  isLoading: Boolean,
  serverError: String?,
  onClearError: () -> Unit,
  onRegister: (fullName: String, email: String, mobileNumber: String, password: String, confirmPassword: String) -> Unit,
  onBackToLogin: () -> Unit,
) {
  BackHandler(enabled = !isLoading) { onBackToLogin() }

  val context = LocalContext.current
  var fullName by rememberSaveable { mutableStateOf("") }
  var email by rememberSaveable { mutableStateOf("") }
  var mobileNumber by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  val neo = LocalNeoColors.current
  val effectiveError = localError ?: serverError

  fun attemptSubmit() {
    val validationError =
      AuthValidation.validateFullNameError(fullName)
        ?: AuthValidation.validateEmailError(email)
        ?: AuthValidation.validateMobileNumberError(mobileNumber, required = true)
        ?: AuthValidation.validatePasswordError(password)
        ?: AuthValidation.validateConfirmPasswordError(password, confirmPassword)
    if (validationError != null) {
      localError = LanguageManager.getString(context, validationError.resId)
      return
    }
    localError = null
    onRegister(fullName, email, mobileNumber, password, confirmPassword)
  }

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
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(48.dp)
              .neoSurface(shape = RoundedCornerShape(15.dp), elevation = 8.dp)
              .clickable(enabled = !isLoading) { onBackToLogin() }
              .testTag("register_back_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            tint = neo.textPrimary,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Animated3DPoliceLogo(
          contentDescription = stringResource(R.string.app_full_title),
          logoSize = 72.dp,
          showPedestal = false,
        )
        Festive2027GreetingPill()

        Text(
          text = stringResource(R.string.title_register),
          style = MaterialTheme.typography.headlineMedium,
          color = neo.textPrimary,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.register_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textSecondary,
          textAlign = TextAlign.Center,
        )

        if (!isOnline) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .neoSurface(
                  shape = RoundedCornerShape(16.dp),
                  elevation = 4.dp,
                  containerColor = neo.statusWarningBg,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Filled.WifiOff, contentDescription = null, tint = StatusWarning)
            Text(
              text = stringResource(R.string.error_check_internet),
              style = MaterialTheme.typography.bodyMedium,
              color = StatusWarning,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        if (!effectiveError.isNullOrBlank()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .neoSurface(
                  shape = RoundedCornerShape(16.dp),
                  elevation = 4.dp,
                  containerColor = neo.statusErrorBg,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("register_error_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = StatusError)
            Text(
              text = effectiveError,
              style = MaterialTheme.typography.bodyMedium,
              color = StatusError,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        NeoPillTextField(
          value = fullName,
          onValueChange = {
            fullName = it
            localError = null
            onClearError()
          },
          placeholder = stringResource(R.string.label_full_name),
          leadingIcon = {
            Icon(Icons.Filled.Badge, contentDescription = null, tint = neo.textSecondary, modifier = Modifier.size(20.dp))
          },
          enabled = !isLoading,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          inputTestTag = "register_name_input",
          modifier = Modifier.fillMaxWidth(),
        )

        NeoPillTextField(
          value = email,
          onValueChange = {
            email = it
            localError = null
            onClearError()
          },
          placeholder = stringResource(R.string.label_email),
          leadingIcon = {
            Icon(Icons.Filled.Email, contentDescription = null, tint = neo.textSecondary, modifier = Modifier.size(20.dp))
          },
          enabled = !isLoading,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
          inputTestTag = "register_email_input",
          modifier = Modifier.fillMaxWidth(),
        )

        NeoPillTextField(
          value = mobileNumber,
          onValueChange = {
            mobileNumber = it
            localError = null
            onClearError()
          },
          placeholder = stringResource(R.string.hint_mobile_short),
          leadingIcon = {
            Icon(Icons.Filled.Phone, contentDescription = null, tint = neo.textSecondary, modifier = Modifier.size(20.dp))
          },
          enabled = !isLoading,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
          inputTestTag = "register_mobile_input",
          modifier = Modifier.fillMaxWidth(),
        )

        NeoPillTextField(
          value = password,
          onValueChange = {
            password = it
            localError = null
            onClearError()
          },
          placeholder = stringResource(R.string.label_password_min),
          leadingIcon = {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = neo.textSecondary, modifier = Modifier.size(20.dp))
          },
          trailingIcon = {
            IconButton(
              onClick = { passwordVisible = !passwordVisible },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription =
                  if (passwordVisible) stringResource(R.string.hide_password)
                  else stringResource(R.string.show_password),
                tint = neo.textSecondary,
                modifier = Modifier.size(20.dp),
              )
            }
          },
          enabled = !isLoading,
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
          inputTestTag = "register_password_input",
          modifier = Modifier.fillMaxWidth(),
        )

        NeoPillTextField(
          value = confirmPassword,
          onValueChange = {
            confirmPassword = it
            localError = null
            onClearError()
          },
          placeholder = stringResource(R.string.label_confirm_password),
          leadingIcon = {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = neo.textSecondary, modifier = Modifier.size(20.dp))
          },
          enabled = !isLoading,
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { attemptSubmit() }),
          inputTestTag = "register_confirm_password_input",
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(4.dp))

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
              .background(brush = buttonGradient, alpha = if (isLoading) 0.75f else 1f)
              .clickable(enabled = !isLoading) { attemptSubmit() }
              .padding(horizontal = 10.dp)
              .testTag("register_submit_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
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
              text = stringResource(R.string.action_register),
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

        Text(
          text = stringResource(R.string.already_have_account),
          style = MaterialTheme.typography.labelLarge,
          color = neo.accentPrimary,
          fontWeight = FontWeight.SemiBold,
          modifier =
            Modifier.clip(RoundedCornerShape(12.dp))
              .clickable(enabled = !isLoading) { onBackToLogin() }
              .padding(horizontal = 12.dp, vertical = 12.dp),
        )
      }
    }
  }
}
