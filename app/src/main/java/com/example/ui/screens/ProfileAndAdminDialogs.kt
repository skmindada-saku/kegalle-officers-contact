package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.AppConfig
import com.example.config.AppLanguage
import com.example.config.LanguageManager
import com.example.data.AuthValidation
import com.example.data.GitHubReleaseInfo
import com.example.model.AuthProviderType
import com.example.model.CsvImportAuditSummary
import com.example.model.UserRole
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.FeedbackBanner
import java.text.DateFormat
import java.util.Date

@Composable
fun ProfileDialog(
  uid: String,
  email: String,
  displayName: String,
  mobileNumber: String,
  role: UserRole,
  providerType: AuthProviderType,
  directoryConsent: Boolean = false,
  isProfileOfflineCached: Boolean = false,
  currentLanguage: AppLanguage = AppLanguage.SINHALA,
  onSelectLanguage: (AppLanguage) -> Unit = {},
  isSaving: Boolean,
  feedback: FeedbackBanner?,
  onDismiss: () -> Unit,
  onSave: (displayName: String, mobileNumber: String, directoryConsent: Boolean) -> Unit,
) {
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  var editedName by rememberSaveable(uid, displayName) { mutableStateOf(displayName) }
  var editedMobile by rememberSaveable(uid, mobileNumber) { mutableStateOf(mobileNumber) }
  var editedConsent by rememberSaveable(uid, directoryConsent) { mutableStateOf(directoryConsent) }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = neo.neoCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Person, contentDescription = null, tint = neo.accentPrimary)
        Text(
          text = stringResource(R.string.title_profile),
          style = MaterialTheme.typography.titleLarge,
          color = neo.textPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              when (providerType) {
                AuthProviderType.GOOGLE -> stringResource(R.string.provider_google)
                AuthProviderType.EMAIL -> stringResource(R.string.provider_email)
                AuthProviderType.PHONE -> stringResource(R.string.provider_phone)
              },
            style = MaterialTheme.typography.labelLarge,
            color = neo.textSecondary,
          )
          Text(
            text =
              if (role == UserRole.ADMIN) stringResource(R.string.role_admin)
              else stringResource(R.string.role_user),
            style = MaterialTheme.typography.labelLarge,
            color = if (role == UserRole.ADMIN) StatusSuccess else neo.accentPrimary,
            fontWeight = FontWeight.Bold,
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .background(if (role == UserRole.ADMIN) neo.statusSuccessBg else neo.statusInfoBg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("profile_role_badge"),
          )
        }

        if (email.isNotBlank()) {
          Text(
            text = email,
            style = MaterialTheme.typography.bodyMedium,
            color = neo.textPrimary,
            fontWeight = FontWeight.Medium,
          )
        }

        if (isProfileOfflineCached) {
          Text(
            text = stringResource(R.string.profile_offline_cached_badge),
            style = MaterialTheme.typography.labelMedium,
            color = neo.textSecondary,
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(neo.statusWarningBg)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("profile_offline_cached_badge"),
          )
        }

        // Strict Privacy Rule: Never display Firebase UID to normal USER accounts.
        if (role == UserRole.ADMIN) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(neo.neoWell)
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                .testTag("admin_reference_uid"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.profile_uid_admin_label),
                style = MaterialTheme.typography.labelMedium,
                color = neo.textSecondary,
              )
              Text(
                text = uid,
                style = MaterialTheme.typography.bodyMedium,
                color = neo.textPrimary,
                maxLines = 1,
              )
            }
            IconButton(
              onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Admin Reference", uid))
                Toast.makeText(
                    context,
                    LanguageManager.getString(context, R.string.profile_uid_copied),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                Icons.Filled.ContentCopy,
                contentDescription = stringResource(R.string.action_copy),
                tint = neo.accentPrimary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        OutlinedTextField(
          value = editedName,
          onValueChange = {
            editedName = it
            localError = null
          },
          label = { Text(stringResource(R.string.label_full_name)) },
          singleLine = true,
          enabled = !isSaving,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = neo.neoWell,
              unfocusedContainerColor = neo.neoWell,
              focusedBorderColor = neo.accentPrimary,
              unfocusedBorderColor = neo.hairline,
            ),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
        )

        OutlinedTextField(
          value = editedMobile,
          onValueChange = {
            editedMobile = it
            localError = null
          },
          label = { Text(stringResource(R.string.label_mobile_required)) },
          placeholder = { Text(stringResource(R.string.hint_mobile_short)) },
          singleLine = true,
          enabled = !isSaving,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = neo.neoWell,
              unfocusedContainerColor = neo.neoWell,
              focusedBorderColor = neo.accentPrimary,
              unfocusedBorderColor = neo.hairline,
            ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
          modifier = Modifier.fillMaxWidth().testTag("profile_mobile_input"),
        )

        // Opt-In Public Directory Sharing Toggle (OFF by default)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(neo.statusInfoBg)
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.profile_directory_consent_label),
              style = MaterialTheme.typography.labelLarge,
              color = neo.textPrimary,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Switch(
              checked = editedConsent,
              onCheckedChange = {
                editedConsent = it
                localError = null
              },
              enabled = !isSaving,
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = StatusSuccess,
                ),
              modifier = Modifier.testTag("profile_directory_consent_switch"),
            )
          }
          Text(
            text = stringResource(R.string.profile_directory_consent_desc),
            style = MaterialTheme.typography.bodySmall,
            color = neo.textSecondary,
          )
        }

        // App Language Selector (Sinhala / English)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(neo.neoWell)
              .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Language,
              contentDescription = null,
              tint = neo.accentPrimary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.language_label),
              style = MaterialTheme.typography.labelLarge,
              color = neo.textPrimary,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LanguageChip(
              label = stringResource(R.string.language_sinhala),
              selected = currentLanguage == AppLanguage.SINHALA,
              onClick = { onSelectLanguage(AppLanguage.SINHALA) },
              modifier = Modifier.weight(1f).testTag("profile_lang_si"),
            )
            LanguageChip(
              label = stringResource(R.string.language_english),
              selected = currentLanguage == AppLanguage.ENGLISH,
              onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
              modifier = Modifier.weight(1f).testTag("profile_lang_en"),
            )
          }
        }

        val messageText = localError ?: feedback?.message
        val messageIsError = localError != null || feedback?.isError == true
        if (!messageText.isNullOrBlank()) {
          Text(
            text = messageText,
            style = MaterialTheme.typography.bodyMedium,
            color = if (messageIsError) StatusError else StatusSuccess,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val err =
            AuthValidation.validateFullNameError(editedName)
              ?: AuthValidation.validateMobileNumberError(editedMobile, required = true)
          if (err != null) {
            localError = LanguageManager.getString(context, err.resId)
          } else {
            localError = null
            onSave(editedName, editedMobile, editedConsent)
          }
        },
        enabled = !isSaving,
        colors = ButtonDefaults.buttonColors(containerColor = neo.accentPrimary),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag("profile_save_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSaving,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
private fun LanguageChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val neo = LocalNeoColors.current
  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(if (selected) neo.accentPrimary else neo.neoCard)
        .border(
          width = 1.dp,
          color = if (selected) neo.accentPrimary else neo.hairline,
          shape = RoundedCornerShape(12.dp),
        )
        .clickable { onClick() }
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) Color.White else neo.textPrimary,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
  }
}

@Composable
fun AdminDashboardDialog(
  totalOfficersCount: Int,
  registeredUsersCount: Int?,
  lastCsvImportSummary: CsvImportAuditSummary?,
  latestReleaseBanner: GitHubReleaseInfo?,
  onAddContact: () -> Unit,
  onOpenCsvImport: () -> Unit,
  onCheckReleases: () -> Unit,
  onDismiss: () -> Unit,
) {
  val neo = LocalNeoColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = neo.neoCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = StatusSuccess)
        Text(
          text = stringResource(R.string.title_admin_dashboard),
          style = MaterialTheme.typography.titleLarge,
          color = neo.textPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(neo.statusSuccessBg)
              .padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              stringResource(R.string.admin_officers_count_label),
              style = MaterialTheme.typography.labelMedium,
              color = neo.textSecondary,
            )
            Text(
              text = totalOfficersCount.toString(),
              style = MaterialTheme.typography.titleLarge,
              color = StatusSuccess,
              fontWeight = FontWeight.Bold,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(
              stringResource(R.string.admin_users_count_label),
              style = MaterialTheme.typography.labelMedium,
              color = neo.textSecondary,
            )
            Text(
              text = registeredUsersCount?.toString() ?: "—",
              style = MaterialTheme.typography.titleLarge,
              color = neo.accentPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        if (lastCsvImportSummary != null) {
          val dateStr =
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
              .format(Date(lastCsvImportSummary.timestampMillis))
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(neo.statusInfoBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = stringResource(R.string.admin_last_csv_title),
              style = MaterialTheme.typography.labelLarge,
              color = StatusInfo,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                stringResource(
                  R.string.admin_last_csv_body,
                  lastCsvImportSummary.importedCount,
                  lastCsvImportSummary.totalRows,
                  lastCsvImportSummary.preservedMobileCount,
                  dateStr,
                ),
              style = MaterialTheme.typography.bodyMedium,
              color = neo.textPrimary,
            )
          }
        }

        HorizontalDivider(color = neo.hairline)

        Button(
          onClick = {
            onDismiss()
            onAddContact()
          },
          colors = ButtonDefaults.buttonColors(containerColor = neo.accentPrimary),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_add_contact_action"),
        ) {
          Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_add_contact))
        }

        OutlinedButton(
          onClick = {
            onDismiss()
            onOpenCsvImport()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_csv_import_action"),
        ) {
          Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.admin_csv_button))
        }

        OutlinedButton(
          onClick = {
            onDismiss()
            onCheckReleases()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
          Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (latestReleaseBanner != null) {
              stringResource(R.string.admin_release_check_with_update, latestReleaseBanner.versionName)
            } else {
              stringResource(R.string.admin_release_check_current, AppConfig.versionName)
            }
          )
        }

        Text(
          text = stringResource(R.string.admin_role_footer),
          style = MaterialTheme.typography.labelMedium,
          color = neo.textSecondary,
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(stringResource(R.string.action_close))
      }
    },
  )
}
