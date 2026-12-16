package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.Animated3DPoliceLogo
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.PoliceRoyalBlue
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.neoAtmosphericBackground
import com.example.ui.theme.neoSurface

@Composable
fun EmailVerificationScreen(
  email: String,
  displayName: String,
  statusMessage: String?,
  isError: Boolean,
  isBusy: Boolean,
  onCheckVerified: () -> Unit,
  onResendEmail: () -> Unit,
  onSignOut: () -> Unit,
) {
  BackHandler(enabled = !isBusy) { onSignOut() }

  val neo = LocalNeoColors.current
  Box(
    modifier =
      Modifier.fillMaxSize()
        .neoAtmosphericBackground()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 460.dp)
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Animated3DPoliceLogo(
        contentDescription = stringResource(R.string.app_full_title),
        logoSize = 86.dp,
        showPedestal = true,
      )

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .neoSurface(shape = RoundedCornerShape(24.dp), elevation = 10.dp)
            .padding(20.dp)
            .testTag("email_verification_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.MarkEmailRead,
          contentDescription = null,
          tint = PoliceRoyalBlue,
          modifier = Modifier.size(44.dp),
        )

        Text(
          text = stringResource(R.string.title_verify_email),
          style = MaterialTheme.typography.titleLarge,
          color = neo.textPrimary,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )

        if (displayName.isNotBlank()) {
          Text(
            text = displayName,
            style = MaterialTheme.typography.titleMedium,
            color = PoliceRoyalBlue,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Text(
          text =
            "නාමාවලියට ප්‍රවේශ වීමට පෙර $email වෙත එවූ සත්‍යාපන සබැඳිය (Verification Link) Click කරන්න. Inbox හි නොපෙනේ නම් Spam/Junk Folder පරීක්ෂා කරන්න.",
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textSecondary,
          textAlign = TextAlign.Center,
        )

        if (!statusMessage.isNullOrBlank()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isError) neo.statusErrorBg else neo.statusInfoBg)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = statusMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = if (isError) StatusError else StatusInfo,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Button(
          onClick = onCheckVerified,
          enabled = !isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = PoliceRoyalBlue),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("check_verified_button"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
          } else {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text("මම Email සත්‍යාපනය කළා — ඉදිරියට යන්න")
        }

        OutlinedButton(
          onClick = onResendEmail,
          enabled = !isBusy,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("resend_verification_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("සත්‍යාපන Email නැවත යවන්න")
        }

        TextButton(
          onClick = onSignOut,
          enabled = !isBusy,
          modifier = Modifier.heightIn(min = 48.dp).testTag("verification_signout_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            tint = StatusSuccess,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("වෙනත් ගිණුමකින් පිවිසෙන්න")
        }
      }
    }
  }
}
