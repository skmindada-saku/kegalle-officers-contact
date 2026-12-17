package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PublicDirectoryUser
import com.example.ui.components.FestiveSnowfallOverlay
import com.example.ui.theme.ContactRowNameStyle
import com.example.ui.theme.ContactRowPhoneStyle
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.neoSurface
import com.example.ui.viewmodel.PublicUsersUiState
import kotlin.math.abs

@Composable
fun RegisteredUsersScreen(
  uiState: PublicUsersUiState,
  filteredUsers: List<PublicDirectoryUser>,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onOpenProfileSettings: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val neo = LocalNeoColors.current
  val totalUsersCount = (uiState as? PublicUsersUiState.Ready)?.users?.size ?: 0

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = neo.bgMid,
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).background(neo.bgMid),
    ) {
      // Curved Theme Header matching ContactsDirectoryScreen
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brush.verticalGradient(listOf(neo.headerGradientStart, neo.headerGradientEnd)))
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.displayCutout)
            .padding(top = 10.dp, bottom = 14.dp),
        contentAlignment = Alignment.TopCenter,
      ) {
        FestiveSnowfallOverlay(
          onHeaderBackground = true,
          modifier = Modifier.matchParentSize(),
        )
        Column(
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).testTag("registered_users_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = stringResource(R.string.action_back),
                  tint = Color.White,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.title_registered_users),
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = stringResource(R.string.registered_users_subtitle, totalUsersCount),
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.88f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            IconButton(
              onClick = onOpenProfileSettings,
              modifier = Modifier.size(48.dp).testTag("registered_users_profile_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = stringResource(R.string.registered_users_manage_consent),
                tint = Color.White,
              )
            }
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 46.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.20f))
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = stringResource(R.string.search_users_hint),
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.85f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                cursorBrush = SolidColor(Color.White),
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .testTag("registered_users_search_input"),
              )
            }
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { onSearchQueryChange("") },
                modifier = Modifier.size(44.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Clear,
                  contentDescription = stringResource(R.string.clear_search),
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      Box(
        modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(
          modifier = Modifier.fillMaxSize().widthIn(max = 680.dp).padding(horizontal = 14.dp),
        ) {
          when (uiState) {
            is PublicUsersUiState.Loading -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(color = neo.accentPrimary)
                  Text(
                    text = stringResource(R.string.registered_users_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = neo.textSecondary,
                  )
                }
              }
            }
            is PublicUsersUiState.Error -> {
              Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center,
              ) {
                Card(
                  colors = CardDefaults.cardColors(containerColor = neo.statusErrorBg),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Error,
                      contentDescription = null,
                      tint = StatusError,
                      modifier = Modifier.size(34.dp),
                    )
                    Text(
                      text = uiState.message,
                      style = MaterialTheme.typography.bodyLarge,
                      color = StatusError,
                    )
                  }
                }
              }
            }
            is PublicUsersUiState.Ready -> {
              LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("registered_users_list"),
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
              ) {
                item(key = "privacy_banner") {
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .neoSurface(
                          shape = RoundedCornerShape(14.dp),
                          elevation = 5.dp,
                          containerColor = neo.statusInfoBg,
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.VerifiedUser,
                      contentDescription = null,
                      tint = neo.accentPrimary,
                      modifier = Modifier.size(20.dp),
                    )
                    Text(
                      text = stringResource(R.string.registered_users_privacy_notice),
                      style = MaterialTheme.typography.bodyMedium,
                      color = neo.textPrimary,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                }

                if (filteredUsers.isEmpty()) {
                  item(key = "empty_registered_users") {
                    Box(
                      modifier = Modifier.fillMaxWidth().padding(28.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Group,
                          contentDescription = null,
                          tint = neo.textSecondary,
                          modifier = Modifier.size(46.dp),
                        )
                        Text(
                          text =
                            if (searchQuery.isBlank()) stringResource(R.string.registered_users_empty)
                            else stringResource(R.string.registered_users_search_empty),
                          style = MaterialTheme.typography.titleMedium,
                          color = neo.textSecondary,
                        )
                        OutlinedButton(
                          onClick = onOpenProfileSettings,
                          modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                          Text(stringResource(R.string.registered_users_manage_consent))
                        }
                      }
                    }
                  }
                } else {
                  itemsIndexed(
                    items = filteredUsers,
                    key = { _, item -> item.id },
                  ) { index, user ->
                    val isFirst = index == 0
                    val isLast = index == filteredUsers.lastIndex
                    val rowShape =
                      RoundedCornerShape(
                        topStart = if (isFirst) 18.dp else 0.dp,
                        topEnd = if (isFirst) 18.dp else 0.dp,
                        bottomStart = if (isLast) 18.dp else 0.dp,
                        bottomEnd = if (isLast) 18.dp else 0.dp,
                      )
                    Column(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(rowShape)
                          .background(neo.neoCard)
                          .border(
                            width = 0.5.dp,
                            color = neo.hairline.copy(alpha = 0.45f),
                            shape = rowShape,
                          )
                    ) {
                      RegisteredUserRow(
                        user = user,
                        onCall = { dialRegisteredUser(context, user.mobileNumber) },
                      )
                      if (!isLast) {
                        HorizontalDivider(
                          thickness = 0.6.dp,
                          color = neo.hairline.copy(alpha = 0.85f),
                          modifier = Modifier.padding(start = 52.dp, end = 12.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RegisteredUserRow(
  user: PublicDirectoryUser,
  onCall: () -> Unit,
) {
  val neo = LocalNeoColors.current
  val hasNumber = user.mobileNumber.isNotBlank()
  val initials = remember(user.displayName) { extractUserInitials(user.displayName) }
  val avatarTint = remember(user.id) { userAvatarColors[abs(user.id.hashCode()) % userAvatarColors.size] }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(enabled = hasNumber) { onCall() }
        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
        .testTag("registered_user_card_${user.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(36.dp)
          .clip(CircleShape)
          .background(avatarTint.copy(alpha = if (neo.isDark) 0.25f else 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = initials,
        style = MaterialTheme.typography.labelMedium,
        color = avatarTint,
        fontWeight = FontWeight.Bold,
      )
    }

    Spacer(modifier = Modifier.width(10.dp))

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      Text(
        text = user.displayName,
        style = ContactRowNameStyle,
        color = neo.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = user.mobileNumber,
        style = ContactRowPhoneStyle,
        color = neo.accentPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    IconButton(
      onClick = onCall,
      enabled = hasNumber,
      modifier = Modifier.size(48.dp).testTag("registered_user_call_${user.id}"),
    ) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(if (hasNumber) neo.statusSuccessBg else neo.neoWell.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Call,
          contentDescription = stringResource(R.string.action_call),
          tint = if (hasNumber) StatusSuccess else neo.textSecondary.copy(alpha = 0.4f),
          modifier = Modifier.size(17.dp),
        )
      }
    }
  }
}

private val userAvatarColors =
  listOf(
    Color(0xFF1D63ED),
    Color(0xFF0284C7),
    Color(0xFF0D9488),
    Color(0xFF4F46E5),
    Color(0xFF16A34A),
  )

private fun extractUserInitials(displayName: String): String {
  val parts =
    displayName
      .trim()
      .split(Regex("\\s+"))
      .filter { token -> token.any { it.isLetter() } }
  return when {
    parts.isEmpty() -> displayName.trim().take(2).ifEmpty { "?" }
    parts.size == 1 -> parts[0].take(2).uppercase()
    else -> "${parts.first().first()}${parts.last().first()}".uppercase()
  }
}

private fun dialRegisteredUser(context: Context, mobileNumber: String) {
  val cleaned = mobileNumber.trim()
  if (cleaned.isEmpty()) return
  val intent =
    Intent(Intent.ACTION_DIAL).apply {
      data = Uri.parse("tel:${Uri.encode(cleaned)}")
    }
  try {
    context.startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(context, context.getString(R.string.no_dialer_app), Toast.LENGTH_SHORT).show()
  }
}
