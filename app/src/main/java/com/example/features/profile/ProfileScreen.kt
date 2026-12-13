package com.example.features.profile

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.example.core.util.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.TonalActionIconButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.isOfficialVerifiedUsername
import com.example.ui.components.lazyListScrollbar
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

private enum class ProfileSubScreen {
    MAIN, EDIT, FOLLOW_LISTS
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileViewModel: ProfileViewModel,
    onStartChatWithUser: (PublicProfile) -> Unit,
    onChangeUsernameClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdminPanel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val accountState by profileViewModel.myAccountState.collectAsStateWithLifecycle()
    val directory by profileViewModel.directoryProfiles.collectAsStateWithLifecycle()
    val followers by profileViewModel.myFollowers.collectAsStateWithLifecycle()
    val following by profileViewModel.myFollowing.collectAsStateWithLifecycle()
    val incomingRequests by profileViewModel.incomingRequests.collectAsStateWithLifecycle()
    val outgoingRequests by profileViewModel.outgoingRequests.collectAsStateWithLifecycle()
    val myPosts by profileViewModel.observePostsForUser(
        targetUid = profileViewModel.currentUserId,
        targetPrivate = false,
        isFollowing = true
    ).collectAsStateWithLifecycle(emptyList())

    val profileContext = LocalContext.current
    val profileScope = rememberCoroutineScope()

    var subScreen by rememberSaveable { mutableStateOf(ProfileSubScreen.MAIN) }
    var followListInitialTab by rememberSaveable { mutableStateOf(0) }
    var inspectedUserUid by rememberSaveable { mutableStateOf<String?>(null) }
    var showOwnerRequestsSheet by rememberSaveable { mutableStateOf(false) }
    var showPostComposer by remember { mutableStateOf(false) }
    var draftPostImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var editingPost by remember { mutableStateOf<ProfilePost?>(null) }

    val postGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            profileScope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    uris.take(6).mapNotNull { uri ->
                        MediaUtils.compressImageUriToDataUrl(
                            context = profileContext,
                            uri = uri,
                            maxDimension = 640,
                            quality = 70,
                            maxBytes = 75_000
                        )
                    }
                }
                if (encoded.isNotEmpty()) {
                    draftPostImages = encoded
                    editingPost = null
                    showPostComposer = true
                } else {
                    Toast.makeText(profileContext, "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (inspectedUserUid != null) {
        val target = directory.firstOrNull { it.uid == inspectedUserUid }
        if (target != null) {
            OtherUserProfileScreen(
                target = target,
                profileViewModel = profileViewModel,
                isFollowing = following.any { it.targetUid == target.uid },
                isRequested = outgoingRequests.any { it.toUid == target.uid },
                myFollowingUids = following.map { it.targetUid }.toSet(),
                onBack = { inspectedUserUid = null },
                onMessageClick = {
                    inspectedUserUid = null
                    onStartChatWithUser(target)
                }
            )
            return
        }
    }

    when (subScreen) {
        ProfileSubScreen.EDIT -> {
            val account = (accountState as? UiState.Success)?.data
            if (account != null) {
                EditProfileScreen(
                    account = account,
                    onBack = { subScreen = ProfileSubScreen.MAIN },
                    onChangeUsernameClick = onChangeUsernameClick,
                    onSave = { name, bio, website, isPrivate, photoUrl, coverUrl ->
                        profileViewModel.updateProfile(
                            displayName = name,
                            bio = bio,
                            website = website,
                            city = "",
                            birthDate = "",
                            privateAccount = isPrivate,
                            photoUrl = photoUrl,
                            coverUrl = coverUrl
                        ) { subScreen = ProfileSubScreen.MAIN }
                    }
                )
                return
            }
        }
        ProfileSubScreen.FOLLOW_LISTS -> {
            FollowListsScreen(
                initialTab = followListInitialTab,
                profileViewModel = profileViewModel,
                onBack = { subScreen = ProfileSubScreen.MAIN },
                onUserClick = { uid -> inspectedUserUid = uid }
            )
            return
        }
        ProfileSubScreen.MAIN -> Unit
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = { Text(strings.profileTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = { showOwnerRequestsSheet = true },
                        modifier = Modifier.testTag("profile_owner_requests_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (incomingRequests.isNotEmpty()) {
                                    Badge(containerColor = PurpleAccent) {
                                        Text(incomingRequests.size.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = strings.requests,
                                    tint = if (incomingRequests.isNotEmpty()) PrimaryBlue else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    TonalActionIconButton(
                        icon = Icons.Rounded.SettingsSuggest,
                        contentDescription = strings.settingsTitle,
                        onClick = onOpenSettings,
                        tint = PrimaryBlue,
                        modifier = Modifier.testTag("profile_settings_button")
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    postGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                containerColor = PrimaryBlue,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("profile_add_post_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = strings.sharePost
                )
            }
        }
    ) { innerPadding ->
        when (val state = accountState) {
            is UiState.Loading -> SkeletonListPlaceholder(count = 4, modifier = Modifier.padding(innerPadding))
            is UiState.Error -> EmptyStateView(
                icon = Icons.Rounded.PersonSearch,
                title = strings.profileTitle,
                subtitle = state.message,
                modifier = Modifier.padding(innerPadding)
            )
            is UiState.Success -> {
                val account = state.data
                if (account == null) {
                    SkeletonListPlaceholder(count = 3, modifier = Modifier.padding(innerPadding))
                    return@Scaffold
                }
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScrollbar(scrollState)
                        .verticalScroll(scrollState)
                ) {
                    // Cover + Overlapping Instagram-style Ring Avatar
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(155.dp)
                                .background(
                                    Brush.linearGradient(listOf(PrimaryBlue, Turquoise, PurpleAccent))
                                )
                        ) {
                            if (account.coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = account.coverUrl,
                                    contentDescription = "Kapak fotoğrafı",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(start = 20.dp)
                                .offset(y = 108.dp)
                                .size(98.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .border(
                                    width = 2.5.dp,
                                    brush = Brush.linearGradient(listOf(Turquoise, PrimaryBlue, PurpleAccent)),
                                    shape = CircleShape
                                )
                                .padding(4.dp)
                        ) {
                            UserAvatar(
                                photoUrl = account.photoUrl,
                                displayName = account.displayName,
                                size = 90.dp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(56.dp))

                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = account.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            VerifiedAccountBadge(
                                username = account.username,
                                iconSize = 22.dp,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (account.privateAccount) PurpleAccent.copy(alpha = 0.14f) else Turquoise.copy(alpha = 0.16f),
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (account.privateAccount) Icons.Rounded.Lock else Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = if (account.privateAccount) PurpleAccent else Turquoise,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (account.privateAccount) strings.privateLabel else strings.publicLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (account.privateAccount) PurpleAccent else Turquoise
                                    )
                                }
                            }
                        }
                        Text(
                            text = "@${account.username}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PrimaryBlue
                        )
                        if (account.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(account.bio, style = MaterialTheme.typography.bodyLarge)
                        }

                        if (account.website.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(account.website) },
                                    leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StatColumn(
                                    count = maxOf(account.followersCount.toInt(), followers.size),
                                    label = strings.followers,
                                    onClick = { followListInitialTab = 0; subScreen = ProfileSubScreen.FOLLOW_LISTS }
                                )
                                StatColumn(
                                    count = maxOf(account.followingCount.toInt(), following.size),
                                    label = strings.following,
                                    onClick = { followListInitialTab = 1; subScreen = ProfileSubScreen.FOLLOW_LISTS }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { subScreen = ProfileSubScreen.EDIT },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.editProfile)
                        }
                        if (onOpenAdminPanel != null && isOfficialVerifiedUsername(account.username)) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                onClick = onOpenAdminPanel,
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = PrimaryBlue.copy(alpha = 0.11f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    PrimaryBlue.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_imachat_admin_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "@imachat Yönetim Merkezi",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryBlue
                                        )
                                        Text(
                                            text = "Bakım modu ve uygulama dışı bildirim gönderimi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    VerifiedAccountBadge(username = account.username, iconSize = 16.dp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                    }

                    ProfilePostsSection(
                        posts = myPosts,
                        isOwner = true,
                        isPrivateLocked = false,
                        onAddPostClick = {
                            postGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onEditPost = { post ->
                            editingPost = post
                            draftPostImages = post.imageUrls
                            showPostComposer = true
                        },
                        onDeletePost = { post ->
                            profileViewModel.deletePost(post.id)
                        }
                    )
                }
            }
        }
    }

    if (showPostComposer) {
        PostComposerSheet(
            initialImages = draftPostImages,
            editingPost = editingPost,
            onDismiss = {
                showPostComposer = false
                editingPost = null
                draftPostImages = emptyList()
            },
            onSave = { title, description, images ->
                val currentEdit = editingPost
                if (currentEdit != null) {
                    profileViewModel.updatePost(currentEdit.id, title, description, images) {
                        showPostComposer = false
                        editingPost = null
                        draftPostImages = emptyList()
                    }
                } else {
                    profileViewModel.createPost(title, description, images) {
                        showPostComposer = false
                        draftPostImages = emptyList()
                    }
                }
            },
            onDeleteExisting = { postId ->
                profileViewModel.deletePost(postId) {
                    showPostComposer = false
                    editingPost = null
                    draftPostImages = emptyList()
                }
            }
        )
    }

    if (showOwnerRequestsSheet) {
        ModalBottomSheet(onDismissRequest = { showOwnerRequestsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.requests} (${incomingRequests.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (incomingRequests.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Lock,
                        title = strings.requests,
                        subtitle = "-",
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    val reqListState = rememberLazyListState()
                    LazyColumn(
                        state = reqListState,
                        modifier = Modifier
                            .height(300.dp)
                            .lazyListScrollbar(reqListState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(incomingRequests, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        UserAvatar(req.fromPhotoUrl, req.fromDisplayName.ifBlank { req.fromUsername }, size = 44.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(req.fromDisplayName.ifBlank { req.fromUsername }, style = MaterialTheme.typography.titleSmall)
                                                VerifiedAccountBadge(username = req.fromUsername, iconSize = 16.dp)
                                            }
                                            Text("@${req.fromUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { profileViewModel.respondToRequest(req, true) }) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Turquoise)
                                        }
                                        IconButton(onClick = { profileViewModel.respondToRequest(req, false) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatColumn(count: Int, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PrimaryBlue
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileScreen(
    account: UserAccount,
    onBack: () -> Unit,
    onChangeUsernameClick: () -> Unit,
    onSave: (String, String, String, Boolean, String?, String?) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var displayName by remember { mutableStateOf(account.displayName) }
    var bio by remember { mutableStateOf(account.bio) }
    var website by remember { mutableStateOf(account.website) }
    var privateAccount by remember { mutableStateOf(account.privateAccount) }
    var newPhotoUrl by remember { mutableStateOf<String?>(null) }
    var newCoverUrl by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri, 512)
                }
                if (compressed != null) {
                    newPhotoUrl = compressed
                } else {
                    Toast.makeText(context, "Profil fotoğrafı yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri, 960)
                }
                if (compressed != null) {
                    newCoverUrl = compressed
                } else {
                    Toast.makeText(context, "Kapak fotoğrafı yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = { Text(strings.editProfile) },
                actions = {
                    TextButton(onClick = {
                        onSave(displayName, bio, website, privateAccount, newPhotoUrl, newCoverUrl)
                    }) {
                        Text(strings.save, color = PrimaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise)))
                    .clickable {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                val cover = newCoverUrl ?: account.coverUrl
                if (cover.isNotBlank()) {
                    AsyncImage(model = cover, contentDescription = "Kapak", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Surface(color = Color.Black.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kapak Fotoğrafını Değiştir", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                UserAvatar(newPhotoUrl ?: account.photoUrl, displayName, size = 64.dp)
                OutlinedButton(onClick = {
                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Text("Profil Fotoğrafını Değiştir")
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Görünen isim") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                onClick = onChangeUsernameClick,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.username, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("@${account.username}", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(strings.edit, color = PrimaryBlue, style = MaterialTheme.typography.labelLarge)
                }
            }
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Biyografi") },
                maxLines = 3,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Default),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = website,
                onValueChange = { website = it },
                label = { Text("Web sitesi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gizli Hesap", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Gizli hesaplarda takip istekleri onay gerektirir",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FollowListsScreen(
    initialTab: Int,
    profileViewModel: ProfileViewModel,
    onBack: () -> Unit,
    onUserClick: (String) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var tab by rememberSaveable { mutableStateOf(initialTab.coerceIn(0, 1)) }
    val followers by profileViewModel.myFollowers.collectAsStateWithLifecycle()
    val following by profileViewModel.myFollowing.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = { Text(strings.connections) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("${strings.followers} (${followers.size})") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("${strings.following} (${following.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))
            when (tab) {
                0 -> if (followers.isEmpty()) {
                    EmptyStateView(Icons.Rounded.PersonAdd, strings.followers, "-")
                } else {
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().lazyListScrollbar(listState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(followers, key = { it.id }) { rel ->
                            Surface(
                                onClick = { onUserClick(rel.followerUid) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    UserAvatar(rel.followerPhotoUrl, rel.followerDisplayName.ifBlank { rel.followerUsername }, size = 44.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(rel.followerDisplayName.ifBlank { rel.followerUsername }, style = MaterialTheme.typography.titleSmall)
                                            VerifiedAccountBadge(username = rel.followerUsername, iconSize = 16.dp)
                                        }
                                        Text("@${rel.followerUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> if (following.isEmpty()) {
                    EmptyStateView(Icons.Rounded.PersonSearch, strings.following, "-")
                } else {
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().lazyListScrollbar(listState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(following, key = { it.id }) { rel ->
                            Surface(
                                onClick = { onUserClick(rel.targetUid) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        UserAvatar(rel.targetPhotoUrl, rel.targetDisplayName.ifBlank { rel.targetUsername }, size = 44.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(rel.targetDisplayName.ifBlank { rel.targetUsername }, style = MaterialTheme.typography.titleSmall)
                                                VerifiedAccountBadge(username = rel.targetUsername, iconSize = 16.dp)
                                            }
                                            Text("@${rel.targetUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    TextButton(onClick = { profileViewModel.unfollow(rel.targetUid) }) {
                                        Text(strings.unfollow)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherUserProfileScreen(
    target: PublicProfile,
    profileViewModel: ProfileViewModel,
    isFollowing: Boolean,
    isRequested: Boolean,
    myFollowingUids: Set<String>,
    onBack: () -> Unit,
    onMessageClick: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val targetFollowers by profileViewModel.observeOtherFollowers(target.uid, target.privateAccount)
        .collectAsStateWithLifecycle(emptyList())
    val canViewPosts = !target.privateAccount || isFollowing
    val targetPosts by profileViewModel.observePostsForUser(
        targetUid = target.uid,
        targetPrivate = target.privateAccount,
        isFollowing = isFollowing
    ).collectAsStateWithLifecycle(emptyList())
    val mutualFollowersCount = targetFollowers.count { it.followerUid in myFollowingUids }
    var showReportDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("@${target.username}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        VerifiedAccountBadge(username = target.username, iconSize = 18.dp)
                    }
                },
                actions = {
                    IconButton(onClick = { profileViewModel.blockUser(target); onBack() }) {
                        Icon(Icons.Rounded.Block, contentDescription = strings.block)
                    }
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Rounded.Flag, contentDescription = strings.report)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise, PurpleAccent)))
            ) {
                if (target.coverUrl.isNotBlank()) {
                    AsyncImage(model = target.coverUrl, contentDescription = "Kapak", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
            Column(modifier = Modifier.padding(20.dp)) {
                UserAvatar(target.photoUrl, target.displayName, size = 78.dp, isOnline = target.onlineNow)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = target.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    VerifiedAccountBadge(
                        username = target.username,
                        iconSize = 22.dp
                    )
                }
                Text("@${target.username}", style = MaterialTheme.typography.bodyMedium, color = PrimaryBlue)
                if (target.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(target.bio, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${target.followersCount} ${strings.followers}  •  ${target.followingCount} ${strings.following}  •  $mutualFollowersCount Ortak",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (isFollowing) profileViewModel.unfollow(target.uid)
                            else profileViewModel.followOrRequest(target)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing || isRequested) MaterialTheme.colorScheme.surfaceVariant else PrimaryBlue,
                            contentColor = if (isFollowing || isRequested) MaterialTheme.colorScheme.onSurface else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            when {
                                isFollowing -> strings.unfollow
                                isRequested -> strings.requestedBtn
                                target.privateAccount -> strings.sendFollowRequest
                                else -> strings.follow
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = onMessageClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.sendMessage)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ProfilePostsSection(
                posts = if (canViewPosts) targetPosts else emptyList(),
                isOwner = false,
                isPrivateLocked = !canViewPosts,
                onAddPostClick = {},
                onEditPost = {},
                onDeletePost = {}
            )
        }
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Spam") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(strings.report) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(strings.report) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    profileViewModel.report(target.uid, "USER", reason, "")
                    showReportDialog = false
                }) { Text(strings.send) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
