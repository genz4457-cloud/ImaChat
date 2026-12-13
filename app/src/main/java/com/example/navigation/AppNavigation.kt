package com.example.navigation

import android.Manifest
import android.app.Application
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.firebase.FirestoreProvider
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatRoom
import com.example.core.model.FontScaleOption
import com.example.core.model.PublicProfile
import com.example.core.model.ThemeMode
import com.example.core.model.UiState
import com.example.core.model.safeEnum
import com.example.core.util.ImaChatNotificationHelper
import com.example.core.util.ThemePreferences
import com.example.features.admin.AdminControlRepository
import com.example.features.admin.AdminControlViewModel
import com.example.features.admin.ImaChatAdminScreen
import com.example.features.admin.MaintenanceLockScreen
import com.example.features.auth.AuthRepository
import com.example.features.auth.AuthScreen
import com.example.features.auth.AuthViewModel
import com.example.features.auth.SplashScreen
import com.example.ui.components.isOfficialVerifiedUsername
import com.example.features.channels.ChannelDetailScreen
import com.example.features.channels.ChannelRepository
import com.example.features.channels.ChannelViewModel
import com.example.features.channels.ChannelsScreen
import com.example.features.chat.ChatDetailScreen
import com.example.features.chat.ChatListScreen
import com.example.features.chat.ChatRepository
import com.example.features.chat.ChatViewModel
import com.example.features.notifications.NotificationsRepository
import com.example.features.notifications.NotificationsScreen
import com.example.features.profile.OtherUserProfileScreen
import com.example.features.profile.ProfileFollowRepository
import com.example.features.profile.ProfileScreen
import com.example.features.profile.ProfileViewModel
import com.example.features.settings.SettingsCategory
import com.example.features.settings.SettingsDetailScreen
import com.example.features.settings.SettingsMainScreen
import com.example.features.settings.SettingsRepository
import com.example.features.settings.SettingsViewModel
import com.example.features.status.StatusRepository
import com.example.features.status.StatusScreen
import com.example.features.status.StatusViewModel
import com.example.features.update.AppUpdateDialog
import com.example.features.update.AppUpdateViewModel
import com.example.ui.theme.PrimaryBlue
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CHAT(
        selectedIcon = Icons.Rounded.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "nav_tab_chat"
    ),
    STATUS(
        selectedIcon = Icons.Rounded.DonutLarge,
        unselectedIcon = Icons.Outlined.DonutLarge,
        testTag = "nav_tab_status"
    ),
    CHANNELS(
        selectedIcon = Icons.Rounded.Campaign,
        unselectedIcon = Icons.Outlined.Campaign,
        testTag = "nav_tab_channels"
    ),
    PROFILE(
        selectedIcon = Icons.Rounded.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle,
        testTag = "nav_tab_profile"
    );

    fun title(strings: AppStrings): String = when (this) {
        CHAT -> strings.tabChat
        STATUS -> strings.tabStatus
        CHANNELS -> strings.tabChannels
        PROFILE -> strings.tabProfile
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun ImaChatRoot(
    themePreferences: ThemePreferences,
    currentLanguage: AppLanguage,
    pendingOpenChatId: String? = null,
    onConsumePendingOpenChatId: () -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val db = remember(application) { FirestoreProvider.get(application) }
    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val scope = rememberCoroutineScope()

    var showSplash by rememberSaveable { mutableStateOf(true) }

    val appUpdateViewModel: AppUpdateViewModel = viewModel(key = "app_update_vm")
    val updateUiState by appUpdateViewModel.uiState.collectAsStateWithLifecycle()
    val rootLifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(showSplash) {
        if (!showSplash) {
            appUpdateViewModel.checkForUpdates(context = context, manual = false)
        }
    }

    DisposableEffect(rootLifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                appUpdateViewModel.onResumeFromSettings(context)
            }
        }
        rootLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            rootLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    val user = currentUser
    if (user == null) {
        val authViewModel: AuthViewModel = viewModel(
            key = "auth_vm",
            factory = viewModelFactory {
                initializer { AuthViewModel(AuthRepository(db, auth)) }
            }
        )
        AuthScreen(
            viewModel = authViewModel,
            currentLanguage = currentLanguage,
            onSelectLanguage = { lang ->
                scope.launch { themePreferences.setLanguageCode(lang.code) }
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedImaChatShell(
                uid = user.uid,
                themePreferences = themePreferences,
                currentLanguage = currentLanguage,
                appUpdateViewModel = appUpdateViewModel,
                pendingOpenChatId = pendingOpenChatId,
                onConsumePendingOpenChatId = onConsumePendingOpenChatId
            )
        }
    }

    AppUpdateDialog(
        state = updateUiState,
        onStartDownload = { appUpdateViewModel.startDownload(context) },
        onInstallNow = { appUpdateViewModel.installApk(context) },
        onOpenInstallPermissionSettings = { },
        onRetry = { appUpdateViewModel.retry(context) },
        onCancelDownload = { appUpdateViewModel.cancelDownload() },
        onDismiss = { appUpdateViewModel.dismissOptionalUpdate() }
    )
}

@Composable
private fun AuthenticatedImaChatShell(
    uid: String,
    themePreferences: ThemePreferences,
    currentLanguage: AppLanguage,
    appUpdateViewModel: AppUpdateViewModel,
    pendingOpenChatId: String? = null,
    onConsumePendingOpenChatId: () -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val db = remember(application) { FirestoreProvider.get(application) }
    val auth = remember { Firebase.auth }
    val strings = LocalAppStrings.current

    val chatViewModel: ChatViewModel = viewModel(
        key = "chat_$uid",
        factory = viewModelFactory {
            initializer { ChatViewModel(ChatRepository(db, auth), uid) }
        }
    )
    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_$uid",
        factory = viewModelFactory {
            initializer { ProfileViewModel(ProfileFollowRepository(db, auth), uid) }
        }
    )
    val statusViewModel: StatusViewModel = viewModel(
        key = "status_$uid",
        factory = viewModelFactory {
            initializer { StatusViewModel(StatusRepository(db, auth), uid) }
        }
    )
    val channelViewModel: ChannelViewModel = viewModel(
        key = "channels_$uid",
        factory = viewModelFactory {
            initializer { ChannelViewModel(ChannelRepository(db, auth), uid) }
        }
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        key = "settings_$uid",
        factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    settingsRepository = SettingsRepository(db, auth),
                    authRepository = AuthRepository(db, auth),
                    notificationsRepository = NotificationsRepository(db, auth),
                    themePreferences = themePreferences,
                    currentUserId = uid
                )
            }
        }
    )
    val adminViewModel: AdminControlViewModel = viewModel(
        key = "admin_$uid",
        factory = viewModelFactory {
            initializer { AdminControlViewModel(AdminControlRepository(db, auth), uid) }
        }
    )

    val myAccountState by profileViewModel.myAccountState.collectAsStateWithLifecycle()
    val myPublicProfile by profileViewModel.myPublicProfile.collectAsStateWithLifecycle()
    val directoryProfiles by profileViewModel.directoryProfiles.collectAsStateWithLifecycle()
    val myFollowers by profileViewModel.myFollowers.collectAsStateWithLifecycle()
    val myFollowing by profileViewModel.myFollowing.collectAsStateWithLifecycle()
    val outgoingRequests by profileViewModel.outgoingRequests.collectAsStateWithLifecycle()
    val blockedUsers by profileViewModel.blockedUsers.collectAsStateWithLifecycle()
    val chatsState by chatViewModel.chatsState.collectAsStateWithLifecycle()
    val statusesState by statusViewModel.statusesState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val notifications by settingsViewModel.notifications.collectAsStateWithLifecycle()
    val maintenanceConfig by adminViewModel.maintenanceConfig.collectAsStateWithLifecycle()
    val systemNotifications by adminViewModel.systemNotifications.collectAsStateWithLifecycle()
    val myModeration by adminViewModel.myModeration.collectAsStateWithLifecycle()
    val myReports by adminViewModel.myReports.collectAsStateWithLifecycle()
    val adminBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()

    val chatFeedback by chatViewModel.actionFeedback.collectAsStateWithLifecycle()
    val profileFeedback by profileViewModel.feedback.collectAsStateWithLifecycle()
    val statusFeedback by statusViewModel.feedback.collectAsStateWithLifecycle()
    val channelFeedback by channelViewModel.feedback.collectAsStateWithLifecycle()
    val settingsFeedback by settingsViewModel.feedback.collectAsStateWithLifecycle()
    val adminFeedback by adminViewModel.feedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(chatFeedback) {
        chatFeedback?.let {
            snackbarHostState.showSnackbar(it)
            chatViewModel.clearFeedback()
        }
    }
    LaunchedEffect(profileFeedback) {
        profileFeedback?.let {
            snackbarHostState.showSnackbar(it)
            profileViewModel.clearFeedback()
        }
    }
    LaunchedEffect(statusFeedback) {
        statusFeedback?.let {
            snackbarHostState.showSnackbar(it)
            statusViewModel.clearFeedback()
        }
    }
    LaunchedEffect(channelFeedback) {
        channelFeedback?.let {
            snackbarHostState.showSnackbar(it)
            channelViewModel.clearFeedback()
        }
    }
    LaunchedEffect(settingsFeedback) {
        settingsFeedback?.let {
            snackbarHostState.showSnackbar(it)
            settingsViewModel.clearFeedback()
        }
    }

    LaunchedEffect(adminFeedback) {
        adminFeedback?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearFeedback()
        }
    }

    var notificationPermissionRequested by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ImaChatNotificationHelper.dispatchUnseenBroadcasts(
                context = context,
                broadcasts = systemNotifications,
                soundEnabled = settings.soundEnabled,
                vibrateEnabled = settings.vibrateEnabled
            )
        }
    }

    LaunchedEffect(uid) {
        ImaChatNotificationHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationPermissionRequested &&
            !ImaChatNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionRequested = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(systemNotifications, uid, settings.soundEnabled, settings.vibrateEnabled) {
        ImaChatNotificationHelper.dispatchUnseenBroadcasts(
            context = context,
            broadcasts = systemNotifications,
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled
        )
    }

    LaunchedEffect(settings.themeMode, settings.fontScale, settings.chatWallpaper) {
        themePreferences.setThemeMode(safeEnum(settings.themeMode, ThemeMode.SYSTEM))
        themePreferences.setFontScale(safeEnum(settings.fontScale, FontScaleOption.MEDIUM))
        themePreferences.setChatWallpaper(settings.chatWallpaper.ifBlank { "DEFAULT" })
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.CHAT) }
    var openChatId by rememberSaveable { mutableStateOf<String?>(null) }
    var openChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var inspectedUserUid by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettingsMain by rememberSaveable { mutableStateOf(false) }
    var showAdminPanel by rememberSaveable { mutableStateOf(false) }
    var selectedSettingsCategoryName by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedSettingsCategory = selectedSettingsCategoryName?.let { name ->
        SettingsCategory.entries.firstOrNull { it.name == name }
    }

    val blockedUids = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val unblockedDirectory = remember(directoryProfiles, blockedUids) {
        directoryProfiles.filter { it.uid !in blockedUids }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val isAppInForeground = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val chatSessionStartMs = remember(uid) { System.currentTimeMillis() }

    LaunchedEffect(pendingOpenChatId) {
        val targetChatId = pendingOpenChatId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        openChatId = targetChatId
        currentTab = MainTab.CHAT
        showNotifications = false
        inspectedUserUid = null
        openChannelId = null
        showSettingsMain = false
        showAdminPanel = false
        selectedSettingsCategoryName = null
        ImaChatNotificationHelper.cancelChatNotification(context, targetChatId)
        onConsumePendingOpenChatId()
    }

    LaunchedEffect(openChatId, isAppInForeground) {
        val activeChat = openChatId
        if (activeChat != null && isAppInForeground) {
            ImaChatNotificationHelper.cancelChatNotification(context, activeChat)
        }
    }

    val currentOpenChatId by rememberUpdatedState(openChatId)
    val currentIsAppInForeground by rememberUpdatedState(isAppInForeground)
    val currentBlockedUids by rememberUpdatedState(blockedUids)
    val currentDirectory by rememberUpdatedState(directoryProfiles)
    val currentSettings by rememberUpdatedState(settings)

    LaunchedEffect(uid, chatViewModel) {
        chatViewModel.chatsState.collect { state ->
            val rooms = (state as? UiState.Success)?.data ?: return@collect
            ImaChatNotificationHelper.dispatchIncomingChatNotifications(
                context = context,
                currentUid = uid,
                rooms = rooms,
                directoryProfiles = currentDirectory,
                blockedUids = currentBlockedUids,
                activeOpenChatId = currentOpenChatId,
                isAppInForeground = currentIsAppInForeground,
                msgNotificationsEnabled = currentSettings.msgNotifications,
                groupNotificationsEnabled = currentSettings.groupNotifications,
                soundEnabled = currentSettings.soundEnabled,
                vibrateEnabled = currentSettings.vibrateEnabled,
                sessionStartMs = chatSessionStartMs
            )
        }
    }

    val allChats: List<ChatRoom> = (chatsState as? UiState.Success)?.data ?: emptyList()
    val activeStatusAuthorUids = remember(statusesState) {
        val nowMs = System.currentTimeMillis()
        (statusesState as? UiState.Success)?.data
            ?.filter { (it.expiresAt?.toDate()?.time ?: Long.MAX_VALUE) > nowMs }
            ?.map { it.authorUid }
            ?.toSet()
            ?: emptySet()
    }
    val totalUnreadChats = remember(allChats, uid) {
        allChats.sumOf { (it.unreadCounts[uid] ?: 0L).toInt() }
    }
    val unreadNotificationsCount = remember(notifications) {
        notifications.count { !it.read }
    }
    val myAccount = (myAccountState as? UiState.Success)?.data
    val effectiveMyProfile = remember(myPublicProfile, myAccount, uid) {
        myPublicProfile ?: myAccount?.let { acc ->
            PublicProfile(
                uid = acc.uid.ifBlank { uid },
                username = acc.username,
                usernameLower = acc.username.trim().lowercase(java.util.Locale.ROOT),
                displayName = acc.displayName.ifBlank { acc.username },
                bio = acc.bio,
                photoUrl = acc.photoUrl,
                coverUrl = acc.coverUrl,
                website = acc.website,
                privateAccount = acc.privateAccount,
                allowMessageWithoutFollow = acc.allowMessageWithoutFollow,
                onlineNow = acc.onlineNow
            )
        } ?: auth.currentUser?.let { firebaseUser ->
            val fallbackName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Kullanıcı"
            val fallbackUsername = fallbackName.trim().lowercase(java.util.Locale.ROOT)
                .filter { it.isLetterOrDigit() || it == '_' || it == '.' }
                .ifBlank { "kullanici" }
            PublicProfile(
                uid = uid,
                username = fallbackUsername,
                usernameLower = fallbackUsername,
                displayName = fallbackName,
                onlineNow = true
            )
        }
    }

    val isOfficialImaChat = isOfficialVerifiedUsername(effectiveMyProfile?.username ?: myAccount?.username)
    val isAccountResolved = (myAccountState !is UiState.Loading) || (myPublicProfile != null)

    LaunchedEffect(isOfficialImaChat) {
        adminViewModel.setAdminMode(isOfficialImaChat)
    }

    LaunchedEffect(uid, effectiveMyProfile?.username, directoryProfiles.size) {
        channelViewModel.ensureOfficialImaChatChannel(effectiveMyProfile, directoryProfiles)
    }

    var moderationClockMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(myModeration?.status, myModeration?.durationLabel, myModeration?.suspendedUntil) {
        moderationClockMs = System.currentTimeMillis()
        while (myModeration?.status == "SUSPENDED" &&
            myModeration?.durationLabel != "Sınırsız" &&
            (myModeration?.suspendedUntil?.toDate()?.time ?: 0L) > System.currentTimeMillis()
        ) {
            kotlinx.coroutines.delay(30_000L)
            moderationClockMs = System.currentTimeMillis()
        }
    }

    val activeModeration = myModeration?.takeIf {
        com.example.features.admin.isUserModerationActive(it, moderationClockMs)
    }

    LaunchedEffect(isAccountResolved, myAccount?.uid, myPublicProfile?.uid, activeModeration?.status) {
        if (isAccountResolved && myAccount == null && myPublicProfile == null && activeModeration == null) {
            AuthRepository(db, auth).restoreReopenedProfileIfNeeded()
        }
    }

    if (activeModeration != null && isAccountResolved && !isOfficialImaChat) {
        com.example.features.admin.AccountModerationLockScreen(
            record = activeModeration,
            myReports = myReports,
            isBusy = adminBusy,
            onSubmitAppeal = { reason, details, onDone ->
                adminViewModel.submitModerationAppeal(reason, details, onDone)
            },
            onSignOut = { settingsViewModel.signOut() }
        )
        return
    }

    if (maintenanceConfig.enabled && isAccountResolved && !isOfficialImaChat) {
        MaintenanceLockScreen(
            config = maintenanceConfig,
            onSignOut = { settingsViewModel.signOut() }
        )
        return
    }

    val isFullScreenOverlay = openChatId != null ||
        openChannelId != null ||
        showNotifications ||
        inspectedUserUid != null ||
        showSettingsMain ||
        showAdminPanel ||
        selectedSettingsCategory != null

    BackHandler(enabled = !isFullScreenOverlay && currentTab != MainTab.CHAT) {
        currentTab = MainTab.CHAT
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!isFullScreenOverlay) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            thickness = 0.5.dp
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.height(64.dp)
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = tab.title(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab == MainTab.CHAT && totalUnreadChats > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    ) {
                                                        Text(
                                                            text = if (totalUnreadChats > 99) "99+" else totalUnreadChats.toString(),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            ) {
                                                Icon(icon, contentDescription = label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding())
                .consumeWindowInsets(outerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (maintenanceConfig.enabled && isOfficialImaChat && !showAdminPanel && !isFullScreenOverlay) {
                    androidx.compose.material3.Surface(
                        color = androidx.compose.ui.graphics.Color(0xFFD97706),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdminPanel = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Construction,
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bakım Modu Açık (@imachat yönetim için dokunun)",
                                style = MaterialTheme.typography.labelMedium,
                                color = androidx.compose.ui.graphics.Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                inspectedUserUid != null -> {
                    val target = directoryProfiles.firstOrNull { it.uid == inspectedUserUid }
                    if (target != null) {
                        OtherUserProfileScreen(
                            target = target,
                            profileViewModel = profileViewModel,
                            isFollowing = myFollowing.any { it.targetUid == target.uid },
                            isRequested = outgoingRequests.any { it.toUid == target.uid },
                            myFollowingUids = myFollowing.map { it.targetUid }.toSet(),
                            onBack = { inspectedUserUid = null },
                            onMessageClick = {
                                val me = effectiveMyProfile ?: return@OtherUserProfileScreen
                                inspectedUserUid = null
                                chatViewModel.startDirectChat(me, target) { chatId ->
                                    openChatId = chatId
                                    currentTab = MainTab.CHAT
                                }
                            }
                        )
                    } else {
                        inspectedUserUid = null
                    }
                }

                showNotifications -> {
                    NotificationsScreen(
                        notifications = notifications,
                        onBack = { showNotifications = false },
                        onMarkRead = { settingsViewModel.markNotificationRead(it) },
                        onMarkAllRead = { settingsViewModel.markAllNotificationsRead() },
                        onDeleteNotification = { settingsViewModel.deleteNotification(it) },
                        onDeleteNotifications = { settingsViewModel.deleteNotifications(it) }
                    )
                }

                openChatId != null -> {
                    ChatDetailScreen(
                        chatId = openChatId!!,
                        chatViewModel = chatViewModel,
                        myProfile = effectiveMyProfile,
                        settings = settings,
                        themePreferences = themePreferences,
                        allChats = allChats,
                        directoryProfiles = directoryProfiles,
                        activeStatusAuthorUids = activeStatusAuthorUids,
                        myFollowingUids = myFollowing.map { it.targetUid }.toSet(),
                        onBack = { openChatId = null },
                        onOpenUserProfile = { targetUid -> inspectedUserUid = targetUid },
                        onBlockUser = { target ->
                            profileViewModel.blockUser(target)
                            openChatId = null
                        },
                        onReport = { targetId, targetType, reason, details ->
                            profileViewModel.report(targetId, targetType, reason, details)
                        }
                    )
                }

                openChannelId != null -> {
                    ChannelDetailScreen(
                        channelId = openChannelId!!,
                        channelViewModel = channelViewModel,
                        myProfile = effectiveMyProfile,
                        directoryProfiles = unblockedDirectory,
                        onBack = { openChannelId = null }
                    )
                }

                selectedSettingsCategory != null -> {
                    SettingsDetailScreen(
                        category = selectedSettingsCategory,
                        account = myAccount,
                        settings = settings,
                        blockedUsers = blockedUsers,
                        currentLanguage = currentLanguage,
                        settingsViewModel = settingsViewModel,
                        appUpdateViewModel = appUpdateViewModel,
                        onUnblockUser = { profileViewModel.unblockUser(it) },
                        onSubmitFeedbackOrReport = { targetId, targetType, reason, details ->
                            profileViewModel.report(targetId, targetType, reason, details)
                        },
                        onOpenArchivedChats = {
                            selectedSettingsCategoryName = null
                            showSettingsMain = false
                            currentTab = MainTab.CHAT
                        },
                        onBack = { selectedSettingsCategoryName = null }
                    )
                }

                showAdminPanel && isOfficialImaChat -> {
                    ImaChatAdminScreen(
                        account = myAccount,
                        currentAdminUid = uid,
                        directoryProfiles = directoryProfiles,
                        adminViewModel = adminViewModel,
                        onBack = { showAdminPanel = false }
                    )
                }

                showSettingsMain -> {
                    SettingsMainScreen(
                        account = myAccount,
                        currentLanguage = currentLanguage,
                        onSelectCategory = { cat -> selectedSettingsCategoryName = cat.name },
                        onSelectLanguage = { lang -> settingsViewModel.setLanguage(lang.code) },
                        onSignOut = { settingsViewModel.signOut() },
                        onOpenAdminPanel = if (isOfficialImaChat) {
                            { showAdminPanel = true }
                        } else null,
                        onBack = { showSettingsMain = false }
                    )
                }

                else -> {
                    Crossfade(
                        targetState = currentTab,
                        animationSpec = tween(180),
                        label = "main_tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            MainTab.CHAT -> ChatListScreen(
                                chatViewModel = chatViewModel,
                                myProfile = effectiveMyProfile,
                                directoryProfiles = unblockedDirectory,
                                activeStatusAuthorUids = activeStatusAuthorUids,
                                unreadNotificationsCount = unreadNotificationsCount,
                                onOpenChat = { chatId -> openChatId = chatId },
                                onOpenUserProfile = { targetUid -> inspectedUserUid = targetUid },
                                onOpenNotifications = { showNotifications = true }
                            )

                            MainTab.STATUS -> StatusScreen(
                                statusViewModel = statusViewModel,
                                myProfile = effectiveMyProfile,
                                followerUids = myFollowers.map { it.followerUid },
                                settings = settings,
                                chats = allChats,
                                directoryProfiles = unblockedDirectory,
                                onShareStatusToChat = { room, story, note, onDone ->
                                    val me = effectiveMyProfile ?: return@StatusScreen
                                    chatViewModel.sendStatusShareMessage(
                                        chatRoom = room,
                                        sender = me,
                                        story = story,
                                        note = note,
                                        onResult = onDone
                                    )
                                },
                                onShareStatusToUser = { targetUser, story, note, onDone ->
                                    val me = effectiveMyProfile ?: return@StatusScreen
                                    chatViewModel.sendStatusShareToUser(
                                        sender = me,
                                        targetProfile = targetUser,
                                        story = story,
                                        note = note,
                                        onResult = onDone
                                    )
                                },
                                onReplyStatusToChat = { story, me, replyText ->
                                    val authorProfile = directoryProfiles.firstOrNull { it.uid == story.authorUid }
                                    chatViewModel.sendStatusReplyMessage(
                                        sender = me,
                                        story = story,
                                        replyText = replyText,
                                        authorProfile = authorProfile
                                    )
                                }
                            )

                            MainTab.CHANNELS -> ChannelsScreen(
                                channelViewModel = channelViewModel,
                                isOfficialImaChat = isOfficialImaChat,
                                onOpenChannel = { chId -> openChannelId = chId }
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                profileViewModel = profileViewModel,
                                onStartChatWithUser = { target ->
                                    val me = effectiveMyProfile ?: return@ProfileScreen
                                    chatViewModel.startDirectChat(me, target) { chatId ->
                                        openChatId = chatId
                                        currentTab = MainTab.CHAT
                                    }
                                },
                                onChangeUsernameClick = {
                                    showSettingsMain = true
                                    selectedSettingsCategoryName = SettingsCategory.ACCOUNT.name
                                },
                                onOpenSettings = { showSettingsMain = true },
                                onOpenAdminPanel = if (isOfficialImaChat) {
                                    { showAdminPanel = true }
                                } else null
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
