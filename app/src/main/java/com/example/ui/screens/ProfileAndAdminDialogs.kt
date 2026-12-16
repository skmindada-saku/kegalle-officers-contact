package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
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
import com.example.data.AuthValidation
import com.example.data.GitHubReleaseInfo
import com.example.model.AuthProviderType
import com.example.model.CsvImportAuditSummary
import com.example.model.UserRole
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.PoliceRoyalBlue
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
  isSaving: Boolean,
  feedback: FeedbackBanner?,
  onDismiss: () -> Unit,
  onSave: (displayName: String, mobileNumber: String) -> Unit,
) {
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  var editedName by rememberSaveable(uid, displayName) { mutableStateOf(displayName) }
  var editedMobile by rememberSaveable(uid, mobileNumber) { mutableStateOf(mobileNumber) }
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
        Icon(Icons.Filled.Person, contentDescription = null, tint = PoliceRoyalBlue)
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
                AuthProviderType.GOOGLE -> "Google ගිණුම"
                AuthProviderType.EMAIL -> "Email / Password"
                AuthProviderType.PHONE -> "Phone OTP"
              },
            style = MaterialTheme.typography.labelLarge,
            color = neo.textSecondary,
          )
          Text(
            text = if (role == UserRole.ADMIN) "ADMIN" else "USER",
            style = MaterialTheme.typography.labelLarge,
            color = if (role == UserRole.ADMIN) StatusSuccess else PoliceRoyalBlue,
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

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(neo.neoWell)
              .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Firebase UID",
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
              cm?.setPrimaryClip(ClipData.newPlainText("Firebase UID", uid))
              Toast.makeText(context, "Firebase UID පිටපත් කරන ලදී.", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              Icons.Filled.ContentCopy,
              contentDescription = "Copy UID",
              tint = PoliceRoyalBlue,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        OutlinedTextField(
          value = editedName,
          onValueChange = {
            editedName = it
            localError = null
          },
          label = { Text("සම්පූර්ණ නම") },
          singleLine = true,
          enabled = !isSaving,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = neo.neoWell,
              unfocusedContainerColor = neo.neoWell,
              focusedBorderColor = PoliceRoyalBlue,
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
          label = { Text("ජංගම දුරකථන අංකය") },
          placeholder = { Text("උදා: 0712345678") },
          singleLine = true,
          enabled = !isSaving,
          shape = RoundedCornerShape(14.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = neo.neoWell,
              unfocusedContainerColor = neo.neoWell,
              focusedBorderColor = PoliceRoyalBlue,
              unfocusedBorderColor = neo.hairline,
            ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
          modifier = Modifier.fillMaxWidth().testTag("profile_mobile_input"),
        )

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
            AuthValidation.validateFullName(editedName)
              ?: AuthValidation.validateMobileNumber(editedMobile, required = true)
          if (err != null) {
            localError = err
          } else {
            localError = null
            onSave(editedName, editedMobile)
          }
        },
        enabled = !isSaving,
        colors = ButtonDefaults.buttonColors(containerColor = PoliceRoyalBlue),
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
            Text("නිලධාරී සම්බන්ධතා", style = MaterialTheme.typography.labelMedium, color = neo.textSecondary)
            Text(
              text = totalOfficersCount.toString(),
              style = MaterialTheme.typography.titleLarge,
              color = StatusSuccess,
              fontWeight = FontWeight.Bold,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("ලියාපදිංචි පරිශීලකයින්", style = MaterialTheme.typography.labelMedium, color = neo.textSecondary)
            Text(
              text = registeredUsersCount?.toString() ?: "—",
              style = MaterialTheme.typography.titleLarge,
              color = PoliceRoyalBlue,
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
              text = "අවසන් CSV Import සාරාංශය",
              style = MaterialTheme.typography.labelLarge,
              color = StatusInfo,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                "සුරකින ලද: ${lastCsvImportSummary.importedCount} / ${lastCsvImportSummary.totalRows} " +
                  "(Preserved: ${lastCsvImportSummary.preservedMobileCount})\nවේලාව: $dateStr",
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
          colors = ButtonDefaults.buttonColors(containerColor = PoliceRoyalBlue),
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
          Text("CSV මඟින් නිලධාරීන් Import කරන්න")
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
            if (latestReleaseBanner != null) "GitHub නවතම Release (v${latestReleaseBanner.versionName})"
            else "GitHub Release පරීක්ෂා කරන්න (v${AppConfig.versionName})"
          )
        }

        Text(
          text =
            "පරිපාලක භූමිකාව (adminUsers/{UID}) Firebase Console තුළින් පමණක් පාලනය කෙරේ. GitHub Release ප්‍රකාශනය RELEASE_GUIDE_SI.md අනුව සිදු කරන්න.",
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
        Text("වසන්න")
      }
    },
  )
}
