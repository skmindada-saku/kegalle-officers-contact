package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.AppConfig
import com.example.ui.components.Animated3DPoliceLogo
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.PoliceRoyalBlue
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.neoAtmosphericBackground
import com.example.ui.theme.neoSurface

@Composable
fun SetupRequiredScreen(
  missingKeys: List<String>,
  detail: String?,
  onCheckUpdates: () -> Unit,
) {
  val neo = LocalNeoColors.current
  Box(
    modifier =
      Modifier.fillMaxSize()
        .neoAtmosphericBackground()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 560.dp)
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Animated3DPoliceLogo(
        contentDescription = stringResource(R.string.app_full_title),
        logoSize = 104.dp,
        showPedestal = true,
      )

      Text(
        text = stringResource(R.string.app_full_title),
        style = MaterialTheme.typography.titleLarge,
        color = neo.textPrimary,
        textAlign = TextAlign.Center,
      )

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .neoSurface(shape = RoundedCornerShape(24.dp), elevation = 10.dp)
            .padding(20.dp)
            .testTag("setup_required_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(neo.statusWarningBg)
              .padding(12.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = StatusWarning,
          )
          Text(
            text = stringResource(R.string.title_setup_required),
            style = MaterialTheme.typography.titleMedium,
            color = StatusWarning,
            fontWeight = FontWeight.Bold,
          )
        }

        Text(
          text =
            "මෙම යෙදුම Firebase Cloud පද්ධතියට සම්බන්ධ කිරීමට පෙර Firebase Configuration Values ඇතුළත් කළ යුතුය.",
          style = MaterialTheme.typography.bodyLarge,
          color = neo.textPrimary,
        )

        if (missingKeys.isNotEmpty()) {
          Text(
            text = "සැකසිය යුතු Configuration Values:",
            style = MaterialTheme.typography.labelLarge,
            color = PoliceRoyalBlue,
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            missingKeys.forEach { key ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Build,
                  contentDescription = null,
                  tint = PoliceRoyalBlue,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = key,
                  style = MaterialTheme.typography.bodyMedium,
                  color = neo.textPrimary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        if (!detail.isNullOrBlank()) {
          Text(
            text = "දෝෂ විස්තරය: $detail",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }

        Text(
          text =
            "පියවර: .env හෝ local.properties ගොනුවේ (හෝ GitHub Actions Secrets තුළ) FIREBASE_API_KEY, FIREBASE_APP_ID සහ FIREBASE_PROJECT_ID සකසා APK එක නැවත Build කරන්න. සවිස්තර උපදෙස් FIREBASE_SETUP_GUIDE_SI.md සහ README_SI.md තුළ ඇත.",
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textSecondary,
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedButton(
          onClick = onCheckUpdates,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("setup_update_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.SystemUpdate,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.update_check_button))
        }

        Text(
          text = "Version ${AppConfig.versionName} (${AppConfig.versionCode})",
          style = MaterialTheme.typography.labelMedium,
          color = neo.textSecondary,
          modifier = Modifier.align(Alignment.CenterHorizontally),
        )
      }
    }
  }
}
