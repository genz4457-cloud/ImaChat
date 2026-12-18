package com.example.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserAccount
import com.example.ui.components.GradientIconBadge
import com.example.ui.components.ImeAwareBackHandler
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.isOfficialVerifiedUsername
import com.example.ui.components.lazyListScrollbar
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

enum class SettingsCategory(
    val icon: ImageVector,
    val gradientColors: List<Color>
) {
    ACCOUNT(
        icon = Icons.Rounded.ManageAccounts,
        gradientColors = listOf(PrimaryBlue, Color(0xFF4F46E5))
    ),
    PRIVACY(
        icon = Icons.Rounded.VerifiedUser,
        gradientColors = listOf(Turquoise, Color(0xFF0EA5E9))
    ),
    NOTIFICATIONS(
        icon = Icons.Rounded.NotificationsActive,
        gradientColors = listOf(PurpleAccent, Color(0xFFD946EF))
    ),
    APPEARANCE(
        icon = Icons.Rounded.ColorLens,
        gradientColors = listOf(PrimaryBlue, Turquoise)
    ),
    CHAT(
        icon = Icons.Rounded.Forum,
        gradientColors = listOf(Color(0xFF10B981), Turquoise)
    ),
    SAVED(
        icon = Icons.Rounded.Bookmarks,
        gradientColors = listOf(Color(0xFFEC4899), PurpleAccent)
    ),
    SECURITY(
        icon = Icons.Rounded.AdminPanelSettings,
        gradientColors = listOf(Color(0xFF6366F1), PurpleAccent)
    ),
    HELP(
        icon = Icons.Rounded.SupportAgent,
        gradientColors = listOf(PrimaryBlue, Color(0xFF06B6D4))
    ),
    ABOUT(
        icon = Icons.Rounded.Info,
        gradientColors = listOf(Turquoise, PurpleAccent)
    );

    fun localizedTitle(strings: AppStrings): String = when (this) {
        ACCOUNT -> strings.catAccount
        PRIVACY -> strings.catPrivacy
        NOTIFICATIONS -> strings.catNotifications
        APPEARANCE -> strings.catAppearance
        CHAT -> strings.catChat
        SAVED -> strings.catSaved
        SECURITY -> strings.catSecurity
        HELP -> strings.catHelp
        ABOUT -> strings.catAbout
    }

    fun localizedSubtitle(strings: AppStrings): String = when (this) {
        ACCOUNT -> strings.catAccountSub
        PRIVACY -> strings.catPrivacySub
        NOTIFICATIONS -> strings.catNotificationsSub
        APPEARANCE -> strings.catAppearanceSub
        CHAT -> strings.catChatSub
        SAVED -> strings.catSavedSub
        SECURITY -> strings.catSecuritySub
        HELP -> strings.catHelpSub
        ABOUT -> strings.catAboutSub
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMainScreen(
    account: UserAccount?,
    currentLanguage: AppLanguage,
    onSelectCategory: (SettingsCategory) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit,
    savedAccountsCount: Int = 1,
    onOpenAccountSwitcher: (() -> Unit)? = null,
    onOpenAdminPanel: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        ImeAwareBackHandler { onBack() }
    }
    val strings = LocalAppStrings.current
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back
                            )
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientIconBadge(
                            icon = Icons.Rounded.SettingsSuggest,
                            gradientColors = listOf(PrimaryBlue, PurpleAccent),
                            size = 32.dp,
                            iconSize = 18.dp,
                            cornerRadius = 10.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    Surface(
                        onClick = { showLanguageSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("settings_language_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Language,
                                contentDescription = strings.language,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentLanguage.nativeName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .lazyListScrollbar(listState),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (account != null) {
                item {
                    Card(
                        onClick = { onSelectCategory(SettingsCategory.ACCOUNT) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                photoUrl = account.photoUrl,
                                displayName = account.displayName,
                                size = 54.dp,
                                hasUnseenStory = true
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = account.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VerifiedAccountBadge(
                                        username = account.username,
                                        iconSize = 17.dp
                                    )
                                }
                                Text(
                                    text = "@${account.username} • ${account.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            if (onOpenAccountSwitcher != null) {
                item(key = "account_switcher_entry") {
                    Card(
                        onClick = onOpenAccountSwitcher,
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_account_switcher_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientIconBadge(
                                icon = Icons.Rounded.SwapHoriz,
                                gradientColors = listOf(PrimaryBlue, Turquoise),
                                size = 44.dp,
                                iconSize = 22.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hesaplar ve Geçiş", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "$savedAccountsCount kayıtlı hesap • Hesap değiştir veya yeni hesap ekle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (account != null && isOfficialVerifiedUsername(account.username) && onOpenAdminPanel != null) {
                item(key = "imachat_admin_entry") {
                    Card(
                        onClick = onOpenAdminPanel,
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = PrimaryBlue.copy(alpha = 0.12f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            PrimaryBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_imachat_admin_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientIconBadge(
                                icon = Icons.Rounded.AdminPanelSettings,
                                gradientColors = listOf(PrimaryBlue, PurpleAccent),
                                size = 44.dp,
                                iconSize = 22.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "@imachat Yönetim Merkezi",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue
                                    )
                                    VerifiedAccountBadge(username = account.username, iconSize = 15.dp)
                                }
                                Text(
                                    text = "Bakım modu uyarısı ve uygulama dışı bildirim gönder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = PrimaryBlue
                            )
                        }
                    }
                }
            }

            items(SettingsCategory.entries) { category ->
                SettingsCategoryCard(
                    category = category,
                    strings = strings,
                    onClick = { onSelectCategory(category) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showSignOutConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.signOut, color = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showLanguageSheet) {
        LanguagePickerSheet(
            currentLanguage = currentLanguage,
            onSelect = onSelectLanguage,
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text(strings.signOut) },
            text = { Text(strings.signOutConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.signOut)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SettingsCategoryCard(
    category: SettingsCategory,
    strings: AppStrings,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_cat_${category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GradientIconBadge(
                icon = category.icon,
                gradientColors = category.gradientColors,
                size = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(category.localizedTitle(strings), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = category.localizedSubtitle(strings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
