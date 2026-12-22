package com.example.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserAccount
import com.example.core.util.SpecialDayKind
import com.example.core.util.SpecialDayResolver
import com.example.features.chat.rememberTodaySpecialDayKey
import com.example.ui.components.ImeAwareBackHandler
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.isOfficialVerifiedUsername
import com.example.ui.components.lazyListScrollbar
import com.example.ui.theme.LocalIsNewYearSnowTheme
import com.example.ui.theme.NewYearSnowOverlay
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueDark
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import com.example.ui.theme.TurquoiseDark

// Harmonized brand-centric palette (eliminates chaotic rainbow tiles)
enum class SettingsCategory(
    val icon: ImageVector,
    val accentColor: Color,
    val gradientColors: List<Color>
) {
    ACCOUNT(
        icon = Icons.Rounded.ManageAccounts,
        accentColor = PrimaryBlue,
        gradientColors = listOf(PrimaryBlue, PrimaryBlueDark)
    ),
    PRIVACY(
        icon = Icons.Rounded.VerifiedUser,
        accentColor = Color(0xFF2B6CB0),
        gradientColors = listOf(Color(0xFF2B6CB0), PrimaryBlue)
    ),
    NOTIFICATIONS(
        icon = Icons.Rounded.NotificationsActive,
        accentColor = Color(0xFF0EA5E9),
        gradientColors = listOf(Color(0xFF0EA5E9), PrimaryBlue)
    ),
    APPEARANCE(
        icon = Icons.Rounded.ColorLens,
        accentColor = PurpleAccent,
        gradientColors = listOf(PurpleAccent, PrimaryBlue)
    ),
    CHAT(
        icon = Icons.Rounded.Forum,
        accentColor = TurquoiseDark,
        gradientColors = listOf(Turquoise, TurquoiseDark)
    ),
    CALLS(
        icon = Icons.Rounded.Call,
        accentColor = Color(0xFF149E9B),
        gradientColors = listOf(Color(0xFF149E9B), PrimaryBlue)
    ),
    SAVED(
        icon = Icons.Rounded.Bookmarks,
        accentColor = Color(0xFF6366F1),
        gradientColors = listOf(Color(0xFF6366F1), PurpleAccent)
    ),
    SECURITY(
        icon = Icons.Rounded.Shield,
        accentColor = Color(0xFF5468D4),
        gradientColors = listOf(Color(0xFF5468D4), PurpleAccent)
    ),
    HELP(
        icon = Icons.Rounded.SupportAgent,
        accentColor = Color(0xFF3B82F6),
        gradientColors = listOf(Color(0xFF3B82F6), Color(0xFF0EA5E9))
    ),
    ABOUT(
        icon = Icons.Rounded.Info,
        accentColor = Color(0xFF64748B),
        gradientColors = listOf(Color(0xFF64748B), Color(0xFF475569))
    );

    fun localizedTitle(strings: AppStrings): String = when (this) {
        ACCOUNT -> strings.catAccount
        PRIVACY -> strings.catPrivacy
        NOTIFICATIONS -> strings.catNotifications
        APPEARANCE -> strings.catAppearance
        CHAT -> strings.catChat
        CALLS -> strings.catCalls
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
        CALLS -> strings.catCallsSub
        SAVED -> strings.catSavedSub
        SECURITY -> strings.catSecuritySub
        HELP -> strings.catHelpSub
        ABOUT -> strings.catAboutSub
    }
}

private data class SettingsSectionGroup(
    val title: String,
    val categories: List<SettingsCategory>
)

private val SETTINGS_GROUPS = listOf(
    SettingsSectionGroup(
        title = "HESAP VE GÜVENLİK",
        categories = listOf(
            SettingsCategory.ACCOUNT,
            SettingsCategory.PRIVACY,
            SettingsCategory.SECURITY
        )
    ),
    SettingsSectionGroup(
        title = "GÖRÜNÜM VE İLETİŞİM",
        categories = listOf(
            SettingsCategory.APPEARANCE,
            SettingsCategory.NOTIFICATIONS,
            SettingsCategory.CHAT,
            SettingsCategory.CALLS
        )
    ),
    SettingsSectionGroup(
        title = "İÇERİK",
        categories = listOf(SettingsCategory.SAVED)
    ),
    SettingsSectionGroup(
        title = "DESTEK VE UYGULAMA",
        categories = listOf(
            SettingsCategory.HELP,
            SettingsCategory.ABOUT
        )
    )
)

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
    val keyboardController = LocalSoftwareKeyboardController.current
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val isOfficialAdmin = account != null && isOfficialVerifiedUsername(account.username) && onOpenAdminPanel != null
    val allSearchEntries = remember(strings, onOpenAccountSwitcher != null, isOfficialAdmin) {
        buildSettingsSearchEntries(
            strings = strings,
            hasAccountSwitcher = onOpenAccountSwitcher != null,
            isOfficialAdmin = isOfficialAdmin
        )
    }
    val normalizedQuery = remember(searchQuery) { normalizeSettingsSearch(searchQuery) }
    val searchResults = remember(normalizedQuery, allSearchEntries) {
        if (normalizedQuery.isBlank()) {
            emptyList()
        } else {
            val tokens = normalizedQuery.split(" ").filter { it.isNotBlank() }
            allSearchEntries.filter { entry ->
                val haystack = normalizeSettingsSearch("${entry.title} ${entry.subtitle} ${entry.sectionLabel} ${entry.keywords}")
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }

    val handleSearchEntryClick: (SettingsSearchEntry) -> Unit = { entry ->
        keyboardController?.hide()
        when (entry.action) {
            SettingsSearchAction.CATEGORY -> entry.category?.let(onSelectCategory)
            SettingsSearchAction.LANGUAGE -> showLanguageSheet = true
            SettingsSearchAction.ACCOUNT_SWITCHER -> onOpenAccountSwitcher?.invoke()
            SettingsSearchAction.ADMIN_PANEL -> onOpenAdminPanel?.invoke()
            SettingsSearchAction.SIGN_OUT -> showSignOutConfirm = true
        }
    }

    val isNewYearTheme = LocalIsNewYearSnowTheme.current
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val todayKey = rememberTodaySpecialDayKey()
    val celebrationBadge = remember(todayKey) { SpecialDayResolver.todayHeaderBadge() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle atmospheric brand wash at the top matching Auth screen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(
                    Brush.verticalGradient(
                        if (isNewYearTheme) {
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                PrimaryBlue.copy(alpha = 0.08f),
                                Turquoise.copy(alpha = 0.03f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.settingsTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (isNewYearTheme && celebrationBadge?.second == SpecialDayKind.NEW_YEAR) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                    ),
                                    modifier = Modifier.testTag("settings_new_year_badge")
                                ) {
                                    Text(
                                        text = celebrationBadge.first,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    actions = {
                        Surface(
                            onClick = { showLanguageSheet = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("settings_language_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = strings.language,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${currentLanguage.flagEmoji} ${currentLanguage.nativeName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "settings_search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Ayar veya özellik ara...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Ayarlarda ara",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("settings_search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Aramayı temizle",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input")
                    )
                }

                if (normalizedQuery.isNotBlank()) {
                    if (searchResults.isEmpty()) {
                        item(key = "settings_search_empty") {
                            SettingsGroupedContainer {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp)
                                        .testTag("settings_search_empty_state"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SettingsIconTile(
                                        icon = Icons.Rounded.Search,
                                        accentColor = PrimaryBlue,
                                        size = 48.dp,
                                        iconSize = 24.dp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "\"${searchQuery.trim()}\" için sonuç bulunamadı",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Arama, gizlilik, şifre, tema veya dil gibi farklı bir kelime deneyin.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "settings_search_results_group") {
                            SettingsSectionHeader(title = "ARAMA SONUÇLARI (${searchResults.size})")
                            Spacer(modifier = Modifier.height(6.dp))
                            SettingsGroupedContainer {
                                searchResults.forEachIndexed { index, entry ->
                                    SettingsRowItem(
                                        icon = entry.icon,
                                        accentColor = entry.accentColor,
                                        title = entry.title,
                                        subtitle = "${entry.sectionLabel} • ${entry.subtitle}",
                                        onClick = { handleSearchEntryClick(entry) },
                                        modifier = Modifier.testTag("settings_search_result_${entry.id}")
                                    )
                                    if (index < searchResults.lastIndex) {
                                        SettingsInsetDivider()
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Unified Profile & Account Hub Card
                    if (account != null || onOpenAccountSwitcher != null) {
                        item(key = "settings_profile_hub") {
                            SettingsProfileHubCard(
                                account = account,
                                savedAccountsCount = savedAccountsCount,
                                onOpenAccount = { onSelectCategory(SettingsCategory.ACCOUNT) },
                                onOpenAccountSwitcher = onOpenAccountSwitcher
                            )
                        }
                    }

                    // Official Admin Entry (harmonized subtle blue card)
                    if (isOfficialAdmin) {
                        item(key = "imachat_admin_entry") {
                            Surface(
                                onClick = onOpenAdminPanel,
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_imachat_admin_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SettingsIconTile(
                                        icon = Icons.Rounded.AdminPanelSettings,
                                        accentColor = PrimaryBlue
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "@imachat Yönetim Merkezi",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            VerifiedAccountBadge(username = account.username, iconSize = 15.dp)
                                        }
                                        Text(
                                            text = "Bakım modu ve sistem duyuruları",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Tidy grouped category sections
                    items(SETTINGS_GROUPS, key = { it.title }) { group ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsSectionHeader(title = group.title)
                            Spacer(modifier = Modifier.height(6.dp))
                            SettingsGroupedContainer {
                                group.categories.forEachIndexed { index, category ->
                                    SettingsRowItem(
                                        icon = category.icon,
                                        accentColor = category.accentColor,
                                        title = category.localizedTitle(strings),
                                        subtitle = category.localizedSubtitle(strings),
                                        onClick = { onSelectCategory(category) },
                                        modifier = Modifier.testTag("settings_cat_${category.name.lowercase()}")
                                    )
                                    if (index < group.categories.lastIndex) {
                                        SettingsInsetDivider()
                                    }
                                }
                            }
                        }
                    }

                    // Distinct clean sign-out card + version label
                    item(key = "settings_sign_out_section") {
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            onClick = { showSignOutConfirm = true },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.20f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("settings_logout_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.signOut,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${strings.appName} • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        if (isNewYearTheme) {
            NewYearSnowOverlay(
                darkTheme = isDarkTheme,
                showTopMist = true,
                intensity = 0.85f
            )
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
                    Text(strings.signOut, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SettingsProfileHubCard(
    account: UserAccount?,
    savedAccountsCount: Int,
    onOpenAccount: () -> Unit,
    onOpenAccountSwitcher: (() -> Unit)?
) {
    val isNewYearTheme = LocalIsNewYearSnowTheme.current
    val washStart = if (isNewYearTheme) MaterialTheme.colorScheme.primary else PrimaryBlue
    val washEnd = if (isNewYearTheme) MaterialTheme.colorScheme.tertiary else Turquoise

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    washStart.copy(alpha = 0.24f),
                    washEnd.copy(alpha = 0.16f),
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            washStart.copy(alpha = 0.06f),
                            washEnd.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            if (account != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAccount)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        photoUrl = account.photoUrl,
                        displayName = account.displayName,
                        size = 58.dp,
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
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "@${account.username}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = account.email,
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

            if (account != null && onOpenAccountSwitcher != null) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (onOpenAccountSwitcher != null) {
                SettingsRowItem(
                    icon = Icons.Rounded.SwapHoriz,
                    accentColor = TurquoiseDark,
                    title = "Hesaplar ve Geçiş",
                    subtitle = "$savedAccountsCount kayıtlı hesap • Değiştir veya yeni hesap ekle",
                    onClick = onOpenAccountSwitcher,
                    modifier = Modifier.testTag("settings_account_switcher_card")
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 0.9.sp,
            fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = 10.dp)
    )
}

@Composable
private fun SettingsGroupedContainer(
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconTile(icon = icon, accentColor = accentColor)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsIconTile(
    icon: ImageVector,
    accentColor: Color,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun SettingsInsetDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
    )
}
