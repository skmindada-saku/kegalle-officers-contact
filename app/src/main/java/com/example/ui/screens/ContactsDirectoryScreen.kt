package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.config.AppLanguage
import com.example.config.LanguageManager
import com.example.data.GitHubReleaseInfo
import com.example.model.CloudSyncStatus
import com.example.model.ContactsUiState
import com.example.model.OfficerContact
import com.example.model.UserRole
import com.example.ui.components.Animated3DPoliceLogo
import com.example.ui.components.Festive2027GreetingPill
import com.example.ui.components.FestiveSnowfallOverlay
import com.example.ui.theme.ContactRowNameStyle
import com.example.ui.theme.ContactRowPhoneStyle
import com.example.ui.theme.LocalFestiveUiState
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.neoSurface
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs

@Composable
fun ContactsDirectoryScreen(
  userEmail: String,
  userDisplayName: String = "",
  userRole: UserRole = UserRole.USER,
  needsMobilePrompt: Boolean = false,
  contactsState: ContactsUiState,
  filteredContacts: List<OfficerContact>,
  searchQuery: String,
  actionMessage: String?,
  availableUpdateBanner: GitHubReleaseInfo?,
  onSearchQueryChange: (String) -> Unit,
  onAddContactClick: () -> Unit,
  onEditContactClick: (OfficerContact) -> Unit,
  onOpenCsvImport: () -> Unit,
  onOpenRegisteredUsers: () -> Unit = {},
  onOpenProfile: () -> Unit = {},
  onDismissMobilePrompt: () -> Unit = {},
  onOpenAdminPanel: () -> Unit = {},
  onCheckUpdates: () -> Unit,
  onLogout: () -> Unit,
  onClearActionMessage: () -> Unit,
  isDarkTheme: Boolean = false,
  onToggleTheme: () -> Unit = {},
  currentLanguage: AppLanguage = AppLanguage.SINHALA,
  onToggleLanguage: () -> Unit = {},
) {
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  val snackbarHostState = remember { SnackbarHostState() }
  var menuExpanded by remember { mutableStateOf(false) }
  var showSecurityInfoDialog by remember { mutableStateOf(false) }
  var showDirectoryStatsDialog by remember { mutableStateOf(false) }
  var filterMissingOnly by rememberSaveable { mutableStateOf(false) }
  var sortAscending by rememberSaveable { mutableStateOf(true) }

  val isAdmin = userRole == UserRole.ADMIN
  val readyContactsState = contactsState as? ContactsUiState.Ready

  LaunchedEffect(actionMessage) {
    if (!actionMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(actionMessage)
      onClearActionMessage()
    }
  }

  val allContacts = (contactsState as? ContactsUiState.Ready)?.contacts.orEmpty()
  val totalCount = allContacts.size
  val missingMobileCount = remember(allContacts) { allContacts.count { it.mobileNumber.isBlank() } }

  val displayedContacts =
    remember(filteredContacts, filterMissingOnly, sortAscending) {
      val base =
        if (filterMissingOnly) filteredContacts.filter { it.mobileNumber.isBlank() }
        else filteredContacts
      if (sortAscending) base else base.reversed()
    }

  val identity = userDisplayName.ifBlank { userEmail }
  val identitySubtitle =
    if (identity.isNotBlank()) stringResource(R.string.header_identity_subtitle, totalCount, identity)
    else stringResource(R.string.header_count_only, totalCount)

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = neo.bgMid,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.navigationBarsPadding().padding(bottom = 84.dp),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).background(neo.bgMid),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Curved Theme Top Header + Role Chip + Search Bar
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
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Animated3DPoliceLogo(
                  contentDescription = stringResource(R.string.app_name),
                  logoSize = 42.dp,
                  showPedestal = false,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = stringResource(R.string.header_all_contacts),
                      style = MaterialTheme.typography.titleLarge,
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    // Role badge pill (clickable: Admin opens Admin Panel, User opens Profile)
                    Row(
                      modifier =
                        Modifier.clip(RoundedCornerShape(10.dp))
                          .background(
                            if (isAdmin) Color(0xFF16A34A) else Color.White.copy(alpha = 0.22f)
                          )
                          .clickable { if (isAdmin) onOpenAdminPanel() else onOpenProfile() }
                          .padding(horizontal = 8.dp, vertical = 3.dp)
                          .testTag("role_badge_pill"),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                      if (isAdmin) {
                        Icon(
                          imageVector = Icons.Filled.AdminPanelSettings,
                          contentDescription = null,
                          tint = Color.White,
                          modifier = Modifier.size(12.dp),
                        )
                      }
                      Text(
                        text =
                          if (isAdmin) stringResource(R.string.role_admin)
                          else stringResource(R.string.role_user),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                  Text(
                    text = identitySubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (LocalFestiveUiState.current.isFestive) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Festive2027GreetingPill()
                  }
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = onOpenProfile,
                  modifier = Modifier.size(48.dp).testTag("header_profile_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = stringResource(R.string.title_profile),
                    tint = Color.White,
                  )
                }

                IconButton(
                  onClick = onToggleTheme,
                  modifier = Modifier.size(48.dp).testTag("directory_theme_toggle"),
                ) {
                  Icon(
                    imageVector =
                      if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = stringResource(R.string.toggle_theme),
                    tint = Color.White,
                  )
                }

                Box {
                  IconButton(
                    onClick = onCheckUpdates,
                    modifier = Modifier.size(48.dp).testTag("header_update_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.SystemUpdate,
                      contentDescription = stringResource(R.string.title_updates),
                      tint = Color.White,
                    )
                  }
                  if (availableUpdateBanner != null) {
                    Box(
                      modifier =
                        Modifier.align(Alignment.TopEnd)
                          .padding(top = 10.dp, end = 10.dp)
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(Color(0xFF22C55E))
                          .border(1.5.dp, Color.White, CircleShape)
                    )
                  }
                }
              }
            }

            HeaderSearchPill(
              query = searchQuery,
              onQueryChange = onSearchQueryChange,
            )
          }
        }

        // Main Contacts Content Area
        Box(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier =
              Modifier.fillMaxSize().widthIn(max = 680.dp).padding(horizontal = 14.dp),
          ) {
            when (contactsState) {
              is ContactsUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    CircularProgressIndicator(color = neo.accentPrimary)
                    Text(
                      text = stringResource(R.string.loading_contacts),
                      style = MaterialTheme.typography.bodyMedium,
                      color = neo.textSecondary,
                    )
                  }
                }
              }
              is ContactsUiState.Error -> {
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
                        text = contactsState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = StatusError,
                      )
                    }
                  }
                }
              }
              is ContactsUiState.Ready -> {
                LiveCloudSyncHeader(
                  readyState = contactsState,
                  onClick = { showDirectoryStatsDialog = true },
                  modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                )

                LazyColumn(
                  modifier = Modifier.fillMaxSize().testTag("contacts_list"),
                  contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                ) {

                  if (needsMobilePrompt) {
                    item(key = "complete_profile_banner") {
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .neoSurface(
                              shape = RoundedCornerShape(14.dp),
                              elevation = 5.dp,
                              containerColor = neo.statusInfoBg,
                            )
                            .clickable { onOpenProfile() }
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("complete_profile_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Row(
                          modifier = Modifier.weight(1f),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = neo.accentPrimary,
                            modifier = Modifier.size(18.dp),
                          )
                          Text(
                            text = stringResource(R.string.profile_mobile_prompt),
                            style = MaterialTheme.typography.labelLarge,
                            color = neo.accentPrimary,
                            maxLines = 2,
                          )
                        }
                        IconButton(
                          onClick = onDismissMobilePrompt,
                          modifier = Modifier.size(48.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = stringResource(R.string.action_close),
                            tint = neo.textSecondary,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(8.dp))
                    }
                  }

                  if (availableUpdateBanner != null) {
                    item(key = "live_update_banner") {
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .neoSurface(
                              shape = RoundedCornerShape(14.dp),
                              elevation = 5.dp,
                              containerColor = neo.statusSuccessBg,
                            )
                            .clickable { onCheckUpdates() }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("live_update_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                          modifier = Modifier.weight(1f),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(18.dp),
                          )
                          Text(
                            text =
                              "${stringResource(R.string.update_available)}: v${availableUpdateBanner.versionName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = StatusSuccess,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        Text(
                          text = stringResource(R.string.action_install),
                          style = MaterialTheme.typography.labelLarge,
                          color = neo.accentPrimary,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                      Spacer(modifier = Modifier.height(8.dp))
                    }
                  }

                  item(key = "contacts_section_header") {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Text(
                          text = stringResource(R.string.contacts_section_count, displayedContacts.size),
                          style = MaterialTheme.typography.titleMedium,
                          color = neo.textPrimary,
                          fontWeight = FontWeight.Bold,
                        )
                        if (filterMissingOnly) {
                          Row(
                            modifier =
                              Modifier.clip(RoundedCornerShape(10.dp))
                                .background(neo.statusWarningBg)
                                .clickable { filterMissingOnly = false }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Text(
                              text = stringResource(R.string.filter_missing_chip),
                              style = MaterialTheme.typography.labelMedium,
                              color = StatusWarning,
                              fontWeight = FontWeight.SemiBold,
                            )
                          }
                        }
                      }

                      Row(
                        modifier =
                          Modifier.heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { sortAscending = !sortAscending }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("sort_toggle_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.SwapVert,
                          contentDescription = null,
                          tint = neo.accentPrimary,
                          modifier = Modifier.size(16.dp),
                        )
                        Text(
                          text =
                            if (sortAscending) stringResource(R.string.sort_az)
                            else stringResource(R.string.sort_za),
                          style = MaterialTheme.typography.labelMedium,
                          color = neo.accentPrimary,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }

                  if (displayedContacts.isEmpty()) {
                    item(key = "empty_contacts") {
                      Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Column(
                          horizontalAlignment = Alignment.CenterHorizontally,
                          verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = neo.textSecondary,
                            modifier = Modifier.size(46.dp),
                          )
                          Text(
                            text = stringResource(R.string.empty_contacts),
                            style = MaterialTheme.typography.titleMedium,
                            color = neo.textSecondary,
                          )
                          if (contactsState.contacts.isEmpty() && isAdmin) {
                            OutlinedButton(
                              onClick = onOpenCsvImport,
                              modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                              Text(stringResource(R.string.csv_import_prompt_empty))
                            }
                          }
                        }
                      }
                    }
                  } else {
                    itemsIndexed(
                      items = displayedContacts,
                      key = { _, item -> item.id },
                    ) { index, contact ->
                      val isFirst = index == 0
                      val isLast = index == displayedContacts.lastIndex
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
                        CompactContactRow(
                          contact = contact,
                          canEdit = isAdmin,
                          onCall = { dialOfficer(context, contact.mobileNumber) },
                          onMessage = { messageOfficer(context, contact.mobileNumber) },
                          onEdit = { onEditContactClick(contact) },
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

      // Role-aware Bottom Navigation Bar
      ContactsBottomNavigationBar(
        isAdmin = isAdmin,
        totalCount = totalCount,
        missingMobileCount = missingMobileCount,
        readyContactsState = readyContactsState,
        filterMissingOnly = filterMissingOnly,
        availableUpdateBanner = availableUpdateBanner,
        menuExpanded = menuExpanded,
        isDarkTheme = isDarkTheme,
        currentLanguage = currentLanguage,
        onContactsTab = { filterMissingOnly = false },
        onToggleFilterMissing = {
          menuExpanded = false
          filterMissingOnly = !filterMissingOnly
        },
        onOpenDirectoryStats = {
          menuExpanded = false
          showDirectoryStatsDialog = true
        },
        onOpenRegisteredUsers = {
          menuExpanded = false
          onOpenRegisteredUsers()
        },
        onOpenCsvImport = onOpenCsvImport,
        onAddContact = onAddContactClick,
        onOpenProfile = {
          menuExpanded = false
          onOpenProfile()
        },
        onOpenAdminPanel = {
          menuExpanded = false
          onOpenAdminPanel()
        },
        onCheckUpdates = {
          menuExpanded = false
          onCheckUpdates()
        },
        onOpenMoreMenu = { menuExpanded = true },
        onDismissMoreMenu = { menuExpanded = false },
        onToggleLanguage = {
          menuExpanded = false
          onToggleLanguage()
        },
        onToggleTheme = {
          menuExpanded = false
          onToggleTheme()
        },
        onShowSecurityInfo = {
          menuExpanded = false
          showSecurityInfoDialog = true
        },
        onLogout = {
          menuExpanded = false
          onLogout()
        },
        modifier = Modifier.align(Alignment.BottomCenter),
      )
    }
  }

  if (showDirectoryStatsDialog) {
    DirectoryAndSyncStatsDialog(
      totalCount = totalCount,
      missingMobileCount = missingMobileCount,
      readyState = readyContactsState,
      filterMissingOnly = filterMissingOnly,
      onToggleFilterMissing = { filterMissingOnly = !filterMissingOnly },
      onShowAllContacts = { filterMissingOnly = false },
      onDismiss = { showDirectoryStatsDialog = false },
    )
  }

  if (showSecurityInfoDialog) {
    AlertDialog(
      onDismissRequest = { showSecurityInfoDialog = false },
      containerColor = neo.neoCard,
      shape = RoundedCornerShape(24.dp),
      title = { Text(stringResource(R.string.security_dialog_title), color = neo.textPrimary) },
      text = {
        Text(
          text = stringResource(R.string.security_dialog_body),
          style = MaterialTheme.typography.bodyMedium,
          color = neo.textSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = { showSecurityInfoDialog = false },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.action_ok))
        }
      },
    )
  }
}

@Composable
private fun HeaderSearchPill(
  query: String,
  onQueryChange: (String) -> Unit,
) {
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
      if (query.isEmpty()) {
        Text(
          text = stringResource(R.string.search_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.85f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
        cursorBrush = SolidColor(Color.White),
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("search_input"),
      )
    }
    if (query.isNotEmpty()) {
      IconButton(
        onClick = { onQueryChange("") },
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

@Composable
private fun LiveCloudSyncHeader(
  readyState: ContactsUiState.Ready,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val neo = LocalNeoColors.current

  val statusLabel =
    when (readyState.syncStatus) {
      CloudSyncStatus.SYNCED -> stringResource(R.string.status_sync_connected)
      CloudSyncStatus.SYNCING ->
        if (readyState.isFromCache) {
          "${stringResource(R.string.sync_syncing)} • ${stringResource(R.string.sync_source_cache_short)}"
        } else {
          stringResource(R.string.sync_syncing)
        }
      CloudSyncStatus.PENDING_WRITES ->
        "${stringResource(R.string.sync_pending)} • ${stringResource(R.string.sync_pending_short)}"
      CloudSyncStatus.OFFLINE_CACHE ->
        "${stringResource(R.string.sync_offline)} • ${stringResource(R.string.sync_source_cache_short)}"
      CloudSyncStatus.ERROR -> stringResource(R.string.sync_failed)
    }

  val statusTint =
    when (readyState.syncStatus) {
      CloudSyncStatus.SYNCED -> StatusSuccess
      CloudSyncStatus.SYNCING -> StatusInfo
      CloudSyncStatus.PENDING_WRITES, CloudSyncStatus.OFFLINE_CACHE -> StatusWarning
      CloudSyncStatus.ERROR -> StatusError
    }

  val statusBg =
    when (readyState.syncStatus) {
      CloudSyncStatus.SYNCED -> neo.statusSuccessBg
      CloudSyncStatus.SYNCING -> neo.statusInfoBg
      CloudSyncStatus.PENDING_WRITES, CloudSyncStatus.OFFLINE_CACHE -> neo.statusWarningBg
      CloudSyncStatus.ERROR -> neo.statusErrorBg
    }

  val statusIcon =
    when (readyState.syncStatus) {
      CloudSyncStatus.SYNCED -> Icons.Filled.CloudDone
      CloudSyncStatus.SYNCING, CloudSyncStatus.PENDING_WRITES -> Icons.Filled.CloudSync
      CloudSyncStatus.OFFLINE_CACHE -> Icons.Filled.CloudOff
      CloudSyncStatus.ERROR -> Icons.Filled.Error
    }

  val lastSyncText = formatLastSuccessfulSync(context, readyState.lastSuccessfulSyncMillis)

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .neoSurface(shape = RoundedCornerShape(14.dp), elevation = 4.dp)
        .clickable { onClick() }
        .padding(horizontal = 12.dp, vertical = 7.dp)
        .testTag("live_cloud_sync_header"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier.size(30.dp).clip(CircleShape).background(statusBg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = statusIcon,
        contentDescription = statusLabel,
        tint = statusTint,
        modifier = Modifier.size(16.dp),
      )
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(statusTint))
        Text(
          text = statusLabel,
          style = MaterialTheme.typography.labelLarge,
          color = neo.textPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = lastSyncText,
        style = MaterialTheme.typography.labelSmall,
        color = neo.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("live_cloud_sync_timestamp"),
      )
    }

    Icon(
      imageVector = Icons.Filled.Sync,
      contentDescription = stringResource(R.string.sync_tap_details),
      tint = neo.accentPrimary.copy(alpha = 0.78f),
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun DirectoryAndSyncStatsDialog(
  totalCount: Int,
  missingMobileCount: Int,
  readyState: ContactsUiState.Ready?,
  filterMissingOnly: Boolean,
  onToggleFilterMissing: () -> Unit,
  onShowAllContacts: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  val isSyncedConfirmed = readyState?.isServerConfirmedSync == true
  val syncHeadline =
    when {
      isSyncedConfirmed -> stringResource(R.string.sync_synced_title)
      readyState?.syncStatus == CloudSyncStatus.SYNCING -> stringResource(R.string.sync_syncing)
      readyState?.syncStatus == CloudSyncStatus.PENDING_WRITES -> stringResource(R.string.sync_pending)
      readyState?.syncStatus == CloudSyncStatus.OFFLINE_CACHE -> stringResource(R.string.sync_offline)
      readyState?.syncStatus == CloudSyncStatus.ERROR -> stringResource(R.string.sync_failed)
      else -> stringResource(R.string.sync_syncing)
    }
  val syncTint =
    when {
      isSyncedConfirmed -> StatusSuccess
      readyState?.syncStatus == CloudSyncStatus.ERROR -> StatusError
      readyState?.syncStatus == CloudSyncStatus.SYNCING -> StatusInfo
      else -> StatusWarning
    }
  val dataSourceText =
    if (readyState != null && !readyState.isFromCache && readyState.isOnline) {
      stringResource(R.string.sync_source_server)
    } else {
      stringResource(R.string.sync_source_cache_short)
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = neo.neoCard,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Sync, contentDescription = null, tint = neo.accentPrimary)
        Text(
          text = stringResource(R.string.directory_stats_title),
          style = MaterialTheme.typography.titleLarge,
          color = neo.textPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().testTag("directory_stats_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(neo.statusInfoBg)
                .clickable {
                  onShowAllContacts()
                  onDismiss()
                }
                .padding(12.dp),
          ) {
            Text(
              text = stringResource(R.string.stat_all_contacts),
              style = MaterialTheme.typography.labelMedium,
              color = neo.textSecondary,
            )
            Text(
              text = totalCount.toString(),
              style = MaterialTheme.typography.titleLarge,
              color = StatusInfo,
              fontWeight = FontWeight.Bold,
            )
          }

          Column(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(neo.statusWarningBg)
                .clickable {
                  onToggleFilterMissing()
                  onDismiss()
                }
                .padding(12.dp),
          ) {
            Text(
              text = stringResource(R.string.stat_missing_mobile),
              style = MaterialTheme.typography.labelMedium,
              color = neo.textSecondary,
            )
            Text(
              text = missingMobileCount.toString(),
              style = MaterialTheme.typography.titleLarge,
              color = StatusWarning,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(neo.neoWell)
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.stat_last_sync),
            style = MaterialTheme.typography.labelMedium,
            color = neo.textSecondary,
          )
          Text(
            text = syncHeadline,
            style = MaterialTheme.typography.titleMedium,
            color = syncTint,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = stringResource(R.string.stats_data_source_label, dataSourceText),
            style = MaterialTheme.typography.bodySmall,
            color = neo.textPrimary,
          )
          Text(
            text =
              if (readyState?.isOnline == true) stringResource(R.string.stats_network_online)
              else stringResource(R.string.stats_network_offline),
            style = MaterialTheme.typography.bodySmall,
            color = neo.textSecondary,
          )
          Text(
            text = formatLastSuccessfulSync(context, readyState?.lastSuccessfulSyncMillis),
            style = MaterialTheme.typography.bodySmall,
            color = neo.textSecondary,
          )
          if (!readyState?.errorBanner.isNullOrBlank()) {
            Text(
              text = readyState!!.errorBanner!!,
              style = MaterialTheme.typography.bodySmall,
              color = StatusError,
            )
          }
        }

        OutlinedButton(
          onClick = {
            onToggleFilterMissing()
            onDismiss()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
          Icon(Icons.Filled.PhoneDisabled, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (filterMissingOnly) stringResource(R.string.show_all_contacts)
            else stringResource(R.string.filter_missing_numbers)
          )
        }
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

private fun formatLastSuccessfulSync(context: Context, timestampMillis: Long?): String {
  if (timestampMillis == null || timestampMillis <= 0L) {
    return LanguageManager.getString(context, R.string.sync_last_never)
  }
  val formatted =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestampMillis))
  return LanguageManager.getString(context, R.string.sync_last_successful, formatted)
}

@Composable
private fun CompactContactRow(
  contact: OfficerContact,
  canEdit: Boolean,
  onCall: () -> Unit,
  onMessage: () -> Unit,
  onEdit: () -> Unit,
) {
  val neo = LocalNeoColors.current
  val hasNumber = contact.mobileNumber.isNotBlank()
  val initials = remember(contact.displayName) { extractInitials(contact.displayName) }
  val avatarTint = remember(contact.id) { avatarColors[abs(contact.id.hashCode()) % avatarColors.size] }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(enabled = hasNumber) { onCall() }
        .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
        .testTag("contact_card_${contact.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(34.dp)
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

    Spacer(modifier = Modifier.width(8.dp))

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
      Text(
        text = contact.displayName,
        style = ContactRowNameStyle,
        color = neo.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text =
          if (hasNumber) contact.mobileNumber
          else stringResource(R.string.no_mobile_number),
        style = ContactRowPhoneStyle,
        color = if (hasNumber) neo.accentPrimary else neo.textSecondary.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onCall,
        enabled = hasNumber,
        modifier = Modifier.size(48.dp).testTag("call_button_${contact.id}"),
      ) {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(
                if (hasNumber) neo.statusSuccessBg else neo.neoWell.copy(alpha = 0.6f)
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Call,
            contentDescription = stringResource(R.string.action_call),
            tint = if (hasNumber) StatusSuccess else neo.textSecondary.copy(alpha = 0.4f),
            modifier = Modifier.size(16.dp),
          )
        }
      }

      IconButton(
        onClick = onMessage,
        enabled = hasNumber,
        modifier = Modifier.size(48.dp).testTag("message_button_${contact.id}"),
      ) {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(
                if (hasNumber) neo.statusInfoBg else neo.neoWell.copy(alpha = 0.6f)
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Message,
            contentDescription = stringResource(R.string.action_message),
            tint = if (hasNumber) neo.accentPrimary else neo.textSecondary.copy(alpha = 0.4f),
            modifier = Modifier.size(15.dp),
          )
        }
      }

      if (canEdit) {
        IconButton(
          onClick = onEdit,
          modifier = Modifier.size(48.dp).testTag("edit_button_${contact.id}"),
        ) {
          Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(neo.neoWell),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = stringResource(R.string.action_edit),
              tint = neo.textSecondary,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ContactsBottomNavigationBar(
  isAdmin: Boolean,
  totalCount: Int,
  missingMobileCount: Int,
  readyContactsState: ContactsUiState.Ready?,
  filterMissingOnly: Boolean,
  availableUpdateBanner: GitHubReleaseInfo?,
  menuExpanded: Boolean,
  isDarkTheme: Boolean,
  currentLanguage: AppLanguage,
  onContactsTab: () -> Unit,
  onToggleFilterMissing: () -> Unit,
  onOpenDirectoryStats: () -> Unit,
  onOpenRegisteredUsers: () -> Unit,
  onOpenCsvImport: () -> Unit,
  onAddContact: () -> Unit,
  onOpenProfile: () -> Unit,
  onOpenAdminPanel: () -> Unit,
  onCheckUpdates: () -> Unit,
  onOpenMoreMenu: () -> Unit,
  onDismissMoreMenu: () -> Unit,
  onToggleLanguage: () -> Unit,
  onToggleTheme: () -> Unit,
  onShowSecurityInfo: () -> Unit,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val neo = LocalNeoColors.current
  Box(
    modifier = modifier.fillMaxWidth().navigationBarsPadding(),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 680.dp)
          .height(64.dp)
          .shadow(
            elevation = 14.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            ambientColor = neo.shadowDark,
            spotColor = neo.shadowDark,
          ),
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      color = neo.neoCard,
      border = BorderStroke(0.8.dp, neo.hairline),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround,
      ) {
        BottomNavItem(
          icon = Icons.Filled.Contacts,
          label = stringResource(R.string.nav_contacts),
          isSelected = true,
          onClick = onContactsTab,
          modifier = Modifier.weight(1f),
        )

        if (isAdmin) {
          BottomNavItem(
            icon = Icons.Filled.UploadFile,
            label = stringResource(R.string.nav_csv_import),
            isSelected = false,
            onClick = onOpenCsvImport,
            modifier = Modifier.weight(1f).testTag("csv_import_menu_button"),
          )

          Spacer(modifier = Modifier.width(68.dp))

          BottomNavItem(
            icon = Icons.Filled.Group,
            label = stringResource(R.string.nav_users),
            isSelected = false,
            onClick = onOpenRegisteredUsers,
            modifier = Modifier.weight(1f).testTag("registered_users_nav_button"),
          )
        } else {
          BottomNavItem(
            icon = Icons.Filled.Group,
            label = stringResource(R.string.nav_users),
            isSelected = false,
            onClick = onOpenRegisteredUsers,
            modifier = Modifier.weight(1f).testTag("registered_users_nav_button"),
          )

          BottomNavItem(
            icon = Icons.Filled.Person,
            label = stringResource(R.string.nav_profile),
            isSelected = false,
            onClick = onOpenProfile,
            modifier = Modifier.weight(1f).testTag("profile_nav_button"),
          )

          BottomNavItem(
            icon = Icons.Filled.SystemUpdate,
            label = stringResource(R.string.nav_updates),
            isSelected = false,
            hasBadge = availableUpdateBanner != null,
            onClick = onCheckUpdates,
            modifier = Modifier.weight(1f).testTag("update_check_menu_button"),
          )
        }

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
          BottomNavItem(
            icon = Icons.Filled.MoreHoriz,
            label = stringResource(R.string.nav_more),
            isSelected = false,
            onClick = onOpenMoreMenu,
            modifier = Modifier.fillMaxWidth().testTag("more_options_button"),
          )

          DropdownMenu(expanded = menuExpanded, onDismissRequest = onDismissMoreMenu) {
            // Moved Directory Summary & Cloud Sync Statistics Header inside More Menu
            val isServerSynced = readyContactsState?.isServerConfirmedSync == true
            val syncText =
              when {
                isServerSynced -> stringResource(R.string.sync_synced_title)
                readyContactsState?.syncStatus == CloudSyncStatus.SYNCING ->
                  stringResource(R.string.sync_syncing)
                readyContactsState?.syncStatus == CloudSyncStatus.PENDING_WRITES ->
                  stringResource(R.string.sync_pending)
                readyContactsState?.syncStatus == CloudSyncStatus.OFFLINE_CACHE ->
                  stringResource(R.string.sync_offline)
                readyContactsState?.syncStatus == CloudSyncStatus.ERROR ->
                  stringResource(R.string.sync_failed)
                else -> stringResource(R.string.sync_syncing)
              }
            val syncColor =
              when {
                isServerSynced -> StatusSuccess
                readyContactsState?.syncStatus == CloudSyncStatus.ERROR -> StatusError
                readyContactsState?.syncStatus == CloudSyncStatus.SYNCING -> StatusInfo
                else -> StatusWarning
              }

            Column(
              modifier =
                Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(neo.neoWell)
                  .padding(10.dp)
                  .testTag("more_menu_summary_section"),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = stringResource(R.string.menu_summary_heading),
                style = MaterialTheme.typography.labelMedium,
                color = neo.accentPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "${stringResource(R.string.stat_all_contacts)}: $totalCount  •  ${stringResource(R.string.stat_missing_mobile)}: $missingMobileCount",
                style = MaterialTheme.typography.labelMedium,
                color = neo.textPrimary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "${stringResource(R.string.stat_last_sync)}: $syncText",
                style = MaterialTheme.typography.labelSmall,
                color = syncColor,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = formatLastSuccessfulSync(context, readyContactsState?.lastSuccessfulSyncMillis),
                style = MaterialTheme.typography.labelSmall,
                color = neo.textSecondary,
              )
            }

            DropdownMenuItem(
              text = { Text(stringResource(R.string.menu_directory_stats)) },
              leadingIcon = { Icon(Icons.Filled.Sync, contentDescription = null, tint = neo.accentPrimary) },
              onClick = onOpenDirectoryStats,
              modifier = Modifier.testTag("more_sync_stats_button"),
            )
            DropdownMenuItem(
              text = {
                Text(
                  if (filterMissingOnly) stringResource(R.string.show_all_contacts)
                  else "${stringResource(R.string.filter_missing_numbers)} ($missingMobileCount)"
                )
              },
              leadingIcon = {
                Icon(Icons.Filled.PhoneDisabled, contentDescription = null, tint = StatusWarning)
              },
              onClick = onToggleFilterMissing,
              modifier = Modifier.testTag("more_filter_missing_button"),
            )
            HorizontalDivider()

            if (isAdmin) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.title_admin_dashboard)) },
                leadingIcon = {
                  Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = StatusSuccess)
                },
                onClick = onOpenAdminPanel,
                modifier = Modifier.testTag("admin_panel_menu_button"),
              )
            }
            DropdownMenuItem(
              text = { Text(stringResource(R.string.title_updates)) },
              leadingIcon = {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = neo.accentPrimary)
              },
              onClick = onCheckUpdates,
              modifier =
                Modifier.testTag(
                  if (isAdmin) "update_check_menu_button" else "more_update_check_menu_button"
                ),
            )
            DropdownMenuItem(
              text = { Text(stringResource(R.string.title_registered_users)) },
              leadingIcon = { Icon(Icons.Filled.Group, contentDescription = null) },
              onClick = onOpenRegisteredUsers,
              modifier = Modifier.testTag("registered_users_menu_button"),
            )
            DropdownMenuItem(
              text = { Text(stringResource(R.string.title_profile)) },
              leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
              onClick = onOpenProfile,
              modifier = Modifier.testTag("profile_menu_button"),
            )
            DropdownMenuItem(
              text = {
                val targetLabel =
                  if (currentLanguage == AppLanguage.SINHALA) stringResource(R.string.language_english)
                  else stringResource(R.string.language_sinhala)
                Text("${stringResource(R.string.language_switch_description)}: $targetLabel")
              },
              leadingIcon = { Icon(Icons.Filled.Language, contentDescription = null) },
              onClick = onToggleLanguage,
              modifier = Modifier.testTag("language_menu_button"),
            )
            DropdownMenuItem(
              text = {
                Text(
                  if (isDarkTheme) stringResource(R.string.theme_light_mode)
                  else stringResource(R.string.theme_dark_mode)
                )
              },
              leadingIcon = {
                Icon(
                  if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                  contentDescription = null,
                )
              },
              onClick = onToggleTheme,
            )
            DropdownMenuItem(
              text = { Text(stringResource(R.string.menu_security_info)) },
              leadingIcon = { Icon(Icons.Filled.Shield, contentDescription = null) },
              onClick = onShowSecurityInfo,
            )
            HorizontalDivider()
            DropdownMenuItem(
              text = { Text(stringResource(R.string.action_logout), color = StatusError) },
              leadingIcon = {
                Icon(
                  Icons.AutoMirrored.Filled.Logout,
                  contentDescription = null,
                  tint = StatusError,
                )
              },
              onClick = onLogout,
              modifier = Modifier.testTag("logout_menu_button"),
            )
          }
        }
      }
    }

    if (isAdmin) {
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .offset(y = (-22).dp)
            .size(60.dp)
            .shadow(
              elevation = 14.dp,
              shape = CircleShape,
              ambientColor = neo.accentPrimary.copy(alpha = 0.65f),
              spotColor = neo.accentPrimary.copy(alpha = 0.65f),
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(neo.headerGradientStart, neo.headerGradientEnd)))
            .border(3.dp, neo.neoCard, CircleShape)
            .clickable { onAddContact() }
            .testTag("add_contact_fab"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = stringResource(R.string.action_add_contact),
          tint = Color.White,
          modifier = Modifier.size(30.dp),
        )
      }
    }
  }
}

@Composable
private fun BottomNavItem(
  icon: ImageVector,
  label: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  hasBadge: Boolean = false,
) {
  val neo = LocalNeoColors.current
  val tint = if (isSelected) neo.accentPrimary else neo.textSecondary
  Column(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable { onClick() }
        .padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(21.dp),
      )
      if (hasBadge) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .offset(x = 3.dp, y = (-2).dp)
              .size(8.dp)
              .clip(CircleShape)
              .background(StatusSuccess)
        )
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontSize = 10.5.sp,
      color = tint,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

private val avatarColors =
  listOf(
    Color(0xFF1D63ED),
    Color(0xFF0284C7),
    Color(0xFF0D9488),
    Color(0xFF4F46E5),
    Color(0xFFD97706),
  )

private fun extractInitials(displayName: String): String {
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

private fun dialOfficer(context: Context, mobileNumber: String) {
  val cleaned = mobileNumber.trim()
  if (cleaned.isEmpty()) return
  val intent =
    Intent(Intent.ACTION_DIAL).apply {
      data = Uri.parse("tel:${Uri.encode(cleaned)}")
    }
  try {
    context.startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(
        context,
        LanguageManager.getString(context, R.string.no_dialer_app),
        Toast.LENGTH_SHORT,
      )
      .show()
  }
}

private fun messageOfficer(context: Context, mobileNumber: String) {
  val cleaned = mobileNumber.trim()
  if (cleaned.isEmpty()) return
  val intent =
    Intent(Intent.ACTION_SENDTO).apply {
      data = Uri.parse("smsto:${Uri.encode(cleaned)}")
    }
  try {
    context.startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(
        context,
        LanguageManager.getString(context, R.string.no_sms_app),
        Toast.LENGTH_SHORT,
      )
      .show()
  }
}
