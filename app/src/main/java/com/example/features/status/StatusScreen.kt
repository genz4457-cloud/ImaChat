package com.example.features.status

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatRoom
import com.example.core.model.MusicDisplayStyle
import com.example.core.model.PublicProfile
import com.example.core.model.StatusPrivacy
import com.example.core.model.StatusStory
import com.example.core.model.StatusType
import com.example.core.model.TextAlignOption
import com.example.core.model.TextPositionOption
import com.example.core.model.UiState
import com.example.core.model.UserSettings
import com.example.core.model.safeEnum
import com.example.core.util.DateFormatUtils
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GradientIconBadge
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.lazyListScrollbar
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusScreen(
    statusViewModel: StatusViewModel,
    myProfile: PublicProfile?,
    followerUids: List<String>,
    settings: UserSettings,
    chats: List<ChatRoom> = emptyList(),
    directoryProfiles: List<PublicProfile> = emptyList(),
    onShareStatusToChat: (ChatRoom, StatusStory, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onShareStatusToUser: (PublicProfile, StatusStory, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onReplyStatusToChat: (StatusStory, PublicProfile, String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val statusesState by statusViewModel.statusesState.collectAsStateWithLifecycle()
    val isPublishing by statusViewModel.isPublishing.collectAsStateWithLifecycle()
    val uid = statusViewModel.currentUserId

    var showComposer by rememberSaveable { mutableStateOf(false) }
    var activeStoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val allStories = (statusesState as? UiState.Success)?.data.orEmpty()
    val activeStory = allStories.firstOrNull { it.id == activeStoryId }

    if (showComposer) {
        VerticalStatusComposerScreen(
            defaultPrivacy = safeEnum(settings.statusPrivacyDefault, StatusPrivacy.PUBLIC).let {
                if (it == StatusPrivacy.CLOSE_FRIENDS) StatusPrivacy.PUBLIC else it
            },
            isPublishing = isPublishing,
            onBack = { showComposer = false },
            onPublishText = { text, fontSize, textColorHex, bgHex, align, pos, privacy, textScale, textOffsetX, textOffsetY, durationSec, music, overlays, pollQuestion, pollOptions, pollOffsetX, pollOffsetY, pollScale, allowShare ->
                val me = myProfile ?: run {
                    statusViewModel.showFeedback("Profil bilgisi yükleniyor, lütfen tekrar deneyin.")
                    return@VerticalStatusComposerScreen
                }
                statusViewModel.publishTextStatus(
                    author = me,
                    text = text,
                    fontSizeSp = fontSize,
                    textColorHex = textColorHex,
                    backgroundColorHex = bgHex,
                    textAlign = align,
                    textPosition = pos,
                    privacy = privacy,
                    followerUids = followerUids,
                    textScale = textScale.toDouble(),
                    textOffsetX = textOffsetX.toDouble(),
                    textOffsetY = textOffsetY.toDouble(),
                    durationSec = durationSec,
                    music = music,
                    overlays = overlays,
                    pollQuestion = pollQuestion,
                    pollOptions = pollOptions,
                    pollOffsetX = pollOffsetX.toDouble(),
                    pollOffsetY = pollOffsetY.toDouble(),
                    pollScale = pollScale.toDouble(),
                    allowShare = allowShare
                ) { showComposer = false }
            },
            onPublishMedia = { type, caption, mediaUrl, privacy, textColorHex, bgHex, fontSize, mediaScale, mediaOffsetX, mediaOffsetY, textScale, textOffsetX, textOffsetY, durationSec, music, overlays, pollQuestion, pollOptions, pollOffsetX, pollOffsetY, pollScale, allowShare ->
                val me = myProfile ?: run {
                    statusViewModel.showFeedback("Profil bilgisi yükleniyor, lütfen tekrar deneyin.")
                    return@VerticalStatusComposerScreen
                }
                statusViewModel.publishMediaStatus(
                    author = me,
                    type = type,
                    caption = caption,
                    mediaUrl = mediaUrl,
                    privacy = privacy,
                    followerUids = followerUids,
                    textColorHex = textColorHex,
                    backgroundColorHex = bgHex,
                    fontSizeSp = fontSize,
                    mediaScale = mediaScale.toDouble(),
                    mediaOffsetX = mediaOffsetX.toDouble(),
                    mediaOffsetY = mediaOffsetY.toDouble(),
                    textScale = textScale.toDouble(),
                    textOffsetX = textOffsetX.toDouble(),
                    textOffsetY = textOffsetY.toDouble(),
                    durationSec = durationSec,
                    music = music,
                    overlays = overlays,
                    pollQuestion = pollQuestion,
                    pollOptions = pollOptions,
                    pollOffsetX = pollOffsetX.toDouble(),
                    pollOffsetY = pollOffsetY.toDouble(),
                    pollScale = pollScale.toDouble(),
                    allowShare = allowShare
                ) { showComposer = false }
            }
        )
        return
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientIconBadge(
                            icon = Icons.Rounded.AutoStories,
                            gradientColors = listOf(Turquoise, PrimaryBlue),
                            size = 32.dp,
                            iconSize = 18.dp,
                            cornerRadius = 10.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.statusTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    Button(
                        onClick = { showComposer = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("add_status_header_button")
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addStatus)
                    }
                }
            )
        },
        floatingActionButton = {
            Surface(
                onClick = { showComposer = true },
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 6.dp,
                color = Color.Transparent,
                modifier = Modifier
                    .size(58.dp)
                    .testTag("add_status_fab")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Turquoise, PrimaryBlue))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = strings.addStatus,
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        when (val state = statusesState) {
            is UiState.Loading -> SkeletonListPlaceholder(count = 5, modifier = Modifier.padding(innerPadding))
            is UiState.Error -> {
                EmptyStateView(
                    icon = Icons.Rounded.AutoStories,
                    title = strings.noStatusesTitle,
                    subtitle = state.message,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            is UiState.Success -> {
                val stories = state.data
                val myStories = stories.filter { it.authorUid == uid }
                val othersStories = stories.filter { it.authorUid != uid }
                val groupedAuthors = othersStories.groupBy { it.authorUid }.values.toList()
                val feedListState = rememberLazyListState()

                LazyColumn(
                    state = feedListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .lazyListScrollbar(feedListState),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 72.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Instagram-style Horizontal Story Ring Strip (Durumum + Takip Edilenler)
                    item {
                        Text(
                            text = strings.recentStories,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clickable {
                                            if (myStories.isNotEmpty()) activeStoryId = myStories.first().id
                                            else showComposer = true
                                        }
                                ) {
                                    Box {
                                        UserAvatar(
                                            photoUrl = myProfile?.photoUrl,
                                            displayName = myProfile?.displayName ?: strings.myStatus,
                                            size = 62.dp,
                                            hasUnseenStory = myStories.isNotEmpty()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(PrimaryBlue)
                                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                                                .clickable { showComposer = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = strings.addStatus,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = strings.myStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            items(groupedAuthors, key = { it.first().authorUid }) { authorStories ->
                                val first = authorStories.first()
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clickable { activeStoryId = first.id }
                                ) {
                                    UserAvatar(
                                        photoUrl = first.authorPhotoUrl,
                                        displayName = first.authorDisplayName,
                                        size = 62.dp,
                                        hasUnseenStory = true
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = first.authorDisplayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // My status card
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (myStories.isNotEmpty()) activeStoryId = myStories.first().id
                                        else showComposer = true
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = myProfile?.photoUrl,
                                    displayName = myProfile?.displayName ?: strings.myStatus,
                                    size = 54.dp,
                                    hasUnseenStory = myStories.isNotEmpty()
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.myStatus,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (myStories.isEmpty()) strings.myStatusEmpty
                                        else "${myStories.size} aktif durumunuz var",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { showComposer = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.addStatus, tint = PrimaryBlue)
                                }
                            }
                        }
                    }

                    if (stories.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.AutoStories,
                                title = strings.noStatusesTitle,
                                subtitle = strings.noStatusesSubtitle,
                                actionLabel = strings.shareFirstStatus,
                                onActionClick = { showComposer = true }
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = strings.allPosts,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(stories, key = { it.id }) { story ->
                            StatusPreviewCard(
                                story = story,
                                onClick = { activeStoryId = story.id }
                            )
                        }
                    }
                }
            }
        }
    }

    if (activeStory != null) {
        StatusViewerDialog(
            story = activeStory,
            currentUid = uid,
            myProfile = myProfile,
            statusViewModel = statusViewModel,
            chats = chats,
            directoryProfiles = directoryProfiles,
            onShareToChat = onShareStatusToChat,
            onShareToUser = onShareStatusToUser,
            onReplyToChat = onReplyStatusToChat,
            onDismiss = { activeStoryId = null }
        )
    }
}

@Composable
private fun StatusPreviewCard(
    story: StatusStory,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                photoUrl = story.authorPhotoUrl,
                displayName = story.authorDisplayName,
                size = 50.dp,
                hasUnseenStory = true
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = story.authorDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    VerifiedAccountBadge(
                        username = story.authorUsername,
                        iconSize = 16.dp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val hasPoll = story.pollQuestion.isNotBlank() && story.pollOptions.size >= 2
                    val typeIcon = when {
                        hasPoll && story.statusType == StatusType.TEXT.name -> Icons.Rounded.Poll
                        story.statusType == StatusType.IMAGE.name -> Icons.Rounded.PhotoCamera
                        story.statusType == StatusType.VIDEO.name -> Icons.Rounded.Videocam
                        else -> Icons.Rounded.TextFields
                    }
                    GradientIconBadge(
                        icon = typeIcon,
                        gradientColors = listOf(PrimaryBlue, Turquoise),
                        size = 20.dp,
                        iconSize = 12.dp,
                        cornerRadius = 6.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val overlayPreview = story.overlays.joinToString(" ") { it.text }.trim()
                    Text(
                        text = when {
                            hasPoll -> "Anket: ${story.pollQuestion}"
                            story.textContent.isNotBlank() -> story.textContent
                            overlayPreview.isNotBlank() -> overlayPreview
                            story.statusType == StatusType.IMAGE.name -> strings.photo
                            story.statusType == StatusType.VIDEO.name -> strings.video
                            else -> strings.statusTitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (story.musicVideoId.isNotBlank() && story.musicTitle.isNotBlank()) {
                    val isMusicHidden = story.musicDisplayStyle == MusicDisplayStyle.HIDDEN.name
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isMusicHidden) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = PurpleAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isMusicHidden) "Sesli durum" else story.musicTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = PurpleAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                val maxDur = if (story.statusType == StatusType.VIDEO.name) 60 else 30
                val effectiveDur = story.durationSec.toInt().let { if (it <= 0) 10 else it }.coerceIn(3, maxDur)
                Text(
                    text = "${DateFormatUtils.formatChatListTime(story.createdAt)} • ${effectiveDur} sn",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFFF5C7C),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = story.likesCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = story.commentsCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusViewerDialog(
    story: StatusStory,
    currentUid: String,
    myProfile: PublicProfile?,
    statusViewModel: StatusViewModel,
    chats: List<ChatRoom>,
    directoryProfiles: List<PublicProfile>,
    onShareToChat: (ChatRoom, StatusStory, String, (Boolean) -> Unit) -> Unit,
    onShareToUser: (PublicProfile, StatusStory, String, (Boolean) -> Unit) -> Unit,
    onReplyToChat: (StatusStory, PublicProfile, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val views by statusViewModel.observeViews(story.id, story.authorUid).collectAsStateWithLifecycle(emptyList())
    val likes by statusViewModel.observeLikes(story.id, story.visibilityPublic, story.authorUid)
        .collectAsStateWithLifecycle(emptyList())
    val comments by statusViewModel.observeComments(story.id, story.visibilityPublic, story.authorUid)
        .collectAsStateWithLifecycle(emptyList())

    var showViewersSheet by remember { mutableStateOf(false) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    var isMusicMuted by remember(story.id) { mutableStateOf(false) }
    var isHoldPaused by remember(story.id) { mutableStateOf(false) }
    var isManualPaused by remember(story.id) { mutableStateOf(false) }
    val isViewerPaused = isHoldPaused || isManualPaused || showViewersSheet || showCommentsSheet || showShareSheet
    val hasMusic = story.musicVideoId.isNotBlank() || story.musicAudioUrl.isNotBlank()
    val hasPoll = story.pollQuestion.isNotBlank() && story.pollOptions.size >= 2

    val maxAllowedSec = if (story.statusType == StatusType.VIDEO.name) 60 else 30
    val effectiveDurationSec = story.durationSec.toInt().let { if (it <= 0) 10 else it }.coerceIn(3, maxAllowedSec)
    var storyProgress by remember(story.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(story.id) {
        myProfile?.let { statusViewModel.recordView(story, it) }
    }

    LaunchedEffect(story.id, isViewerPaused, effectiveDurationSec) {
        if (isViewerPaused) return@LaunchedEffect
        val totalMs = (effectiveDurationSec * 1000L).coerceAtLeast(3000L)
        val stepMs = 50L
        val increment = stepMs.toFloat() / totalMs.toFloat()
        while (storyProgress < 1f) {
            delay(stepMs)
            storyProgress = (storyProgress + increment).coerceAtMost(1f)
        }
        onDismiss()
    }

    val isLikedByMe = likes.any { it.likerUid == currentUid }
    val textColor = parseColorSafe(story.textColorHex, Color.White)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(parseColorSafe(story.backgroundColorHex, Color(0xFF1A222E)))
                .safeDrawingPadding()
        ) {
            // Hold anywhere on the status canvas to pause; release to resume
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(story.id) {
                        detectTapGestures(
                            onPress = {
                                isHoldPaused = true
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    isHoldPaused = false
                                }
                            }
                        )
                    }
                    .testTag("status_viewer_hold_pause_area")
            )
            if (hasMusic) {
                HiddenYouTubeAudioEngine(
                    videoId = story.musicVideoId,
                    directAudioUrl = story.musicAudioUrl,
                    trackTitle = story.musicTitle,
                    trackArtist = story.musicArtist,
                    startSec = story.musicStartSec.toInt().coerceAtLeast(0),
                    isPlaying = !isViewerPaused,
                    isMuted = isMusicMuted
                )
            }
            val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val clampedMediaScale = story.mediaScale.toFloat().coerceIn(0.45f, 3.0f)
            val clampedMediaOffsetX = story.mediaOffsetX.toFloat().coerceIn(-0.48f, 0.48f)
            val clampedMediaOffsetY = story.mediaOffsetY.toFloat().coerceIn(-0.48f, 0.48f)
            val clampedTextScale = story.textScale.toFloat().coerceIn(0.5f, 2.8f)
            val clampedTextOffsetX = story.textOffsetX.toFloat().coerceIn(-0.46f, 0.46f)
            val clampedTextOffsetY = story.textOffsetY.toFloat().coerceIn(-0.46f, 0.46f)

            // Media Content Layer
            when (story.statusType) {
                StatusType.IMAGE.name -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(story.mediaUrl).crossfade(true).build(),
                        contentDescription = "Durum görseli",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = clampedMediaScale,
                                scaleY = clampedMediaScale,
                                translationX = clampedMediaOffsetX * canvasWidthPx,
                                translationY = clampedMediaOffsetY * canvasHeightPx
                            )
                    )
                }
                StatusType.VIDEO.name -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.PlayCircleOutline,
                            contentDescription = "Videoyu oynat",
                            tint = Color.White,
                            modifier = Modifier
                                .size(76.dp)
                                .clickable {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(story.mediaUrl)))
                                    } catch (_: Exception) {
                                    }
                                }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Videoyu Oynat", color = Color.White)
                    }
                }
            }

            // Multi-Overlay Layer (Text + Emoji) or Legacy Single-Text Fallback
            if (story.overlays.isNotEmpty()) {
                story.overlays.forEach { item ->
                    val isEmoji = item.kind == "EMOJI"
                    val itemTextColor = parseColorSafe(item.textColorHex, Color.White)
                    val itemBgColor = if (item.bgColorHex == "TRANSPARENT" || item.bgColorHex.isBlank()) {
                        Color.Transparent
                    } else {
                        parseColorSafe(item.bgColorHex, Color.Black).copy(alpha = 0.72f)
                    }
                    val overlayScale = item.scale.toFloat().coerceIn(0.45f, 3.6f)
                    val overlayX = item.x.toFloat().coerceIn(-0.46f, 0.46f)
                    val overlayY = item.y.toFloat().coerceIn(-0.46f, 0.46f)

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp, vertical = 96.dp)
                            .graphicsLayer(
                                scaleX = overlayScale,
                                scaleY = overlayScale,
                                translationX = overlayX * canvasWidthPx,
                                translationY = overlayY * canvasHeightPx
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isEmoji) Color.Transparent else itemBgColor)
                            .padding(horizontal = if (isEmoji) 6.dp else 14.dp, vertical = if (isEmoji) 4.dp else 8.dp)
                    ) {
                        if (isEmoji) {
                            Text(
                                text = item.text,
                                fontSize = item.fontSizeSp.toInt().coerceIn(24, 60).sp
                            )
                        } else {
                            Text(
                                text = item.text,
                                color = itemTextColor,
                                fontSize = item.fontSizeSp.toInt().coerceIn(14, 42).sp,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    shadow = Shadow(color = Color.Black.copy(alpha = 0.45f), blurRadius = 6f)
                                ),
                                textAlign = when (safeEnum(item.textAlign, TextAlignOption.CENTER)) {
                                    TextAlignOption.START -> TextAlign.Start
                                    TextAlignOption.CENTER -> TextAlign.Center
                                    TextAlignOption.END -> TextAlign.End
                                }
                            )
                        }
                    }
                }
            } else if (story.textContent.isNotBlank()) {
                val alignment = if (story.statusType == StatusType.TEXT.name) {
                    when (safeEnum(story.textPosition, TextPositionOption.CENTER)) {
                        TextPositionOption.TOP -> Alignment.TopCenter
                        TextPositionOption.CENTER -> Alignment.Center
                        TextPositionOption.BOTTOM -> Alignment.BottomCenter
                    }
                } else {
                    Alignment.Center
                }
                Box(
                    modifier = Modifier
                        .align(alignment)
                        .padding(horizontal = 24.dp, vertical = 96.dp)
                        .graphicsLayer(
                            scaleX = clampedTextScale,
                            scaleY = clampedTextScale,
                            translationX = clampedTextOffsetX * canvasWidthPx,
                            translationY = clampedTextOffsetY * canvasHeightPx
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (story.statusType != StatusType.TEXT.name) Color.Black.copy(alpha = 0.35f)
                            else Color.Transparent
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = story.textContent,
                        color = textColor,
                        fontSize = story.fontSizeSp.toInt().coerceIn(14, 42).sp,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            shadow = Shadow(color = Color.Black.copy(alpha = 0.45f), blurRadius = 6f)
                        ),
                        textAlign = when (safeEnum(story.textAlign, TextAlignOption.CENTER)) {
                            TextAlignOption.START -> TextAlign.Start
                            TextAlignOption.CENTER -> TextAlign.Center
                            TextAlignOption.END -> TextAlign.End
                        }
                    )
                }
            }

            // Interactive Poll Layer
            if (hasPoll) {
                val pollS = story.pollScale.toFloat().coerceIn(0.6f, 1.5f)
                val pollX = story.pollOffsetX.toFloat().coerceIn(-0.42f, 0.42f)
                val pollY = story.pollOffsetY.toFloat().coerceIn(-0.42f, 0.42f)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .graphicsLayer(
                            scaleX = pollS,
                            scaleY = pollS,
                            translationX = pollX * canvasWidthPx,
                            translationY = pollY * canvasHeightPx
                        )
                ) {
                    StatusPollCard(
                        question = story.pollQuestion,
                        options = story.pollOptions,
                        votes = story.pollVotes,
                        currentUid = currentUid,
                        interactive = currentUid.isNotBlank(),
                        onVote = { optionIndex -> statusViewModel.votePoll(story, optionIndex) }
                    )
                }
            }

            val musicDisplayStyle = safeEnum(story.musicDisplayStyle, MusicDisplayStyle.GLASS_PILL)
            // Top bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)))
                    .padding(14.dp)
            ) {
                LinearProgressIndicator(
                    progress = { storyProgress },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        UserAvatar(story.authorPhotoUrl, story.authorDisplayName, size = 40.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = story.authorDisplayName,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                VerifiedAccountBadge(
                                    username = story.authorUsername,
                                    iconSize = 16.dp,
                                    forceDarkSurface = true
                                )
                            }
                            Text(
                                text = buildString {
                                    append("${DateFormatUtils.formatChatListTime(story.createdAt)} • ${effectiveDurationSec} sn")
                                    if (isManualPaused || isHoldPaused) {
                                        append(" • Durduruldu")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isManualPaused || isHoldPaused) Turquoise else Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isManualPaused = !isManualPaused },
                            modifier = Modifier.testTag("status_viewer_pause_toggle")
                        ) {
                            Icon(
                                imageVector = if (isManualPaused || isHoldPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isManualPaused || isHoldPaused) "Durumu devam ettir" else "Durumu durdur",
                                tint = if (isManualPaused || isHoldPaused) Turquoise else Color.White
                            )
                        }
                        if (hasMusic && musicDisplayStyle == MusicDisplayStyle.HIDDEN) {
                            IconButton(
                                onClick = { isMusicMuted = !isMusicMuted },
                                modifier = Modifier.testTag("status_music_mute_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isMusicMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isMusicMuted) "Sesi Aç" else "Sesi Kapat",
                                    tint = Color.White
                                )
                            }
                        }
                        if (story.authorUid == currentUid) {
                            IconButton(
                                onClick = { statusViewModel.toggleAllowShare(story) },
                                modifier = Modifier.testTag("status_viewer_share_permission_toggle")
                            ) {
                                Icon(
                                    imageVector = if (story.allowShare) Icons.Rounded.Share else Icons.Rounded.Lock,
                                    contentDescription = if (story.allowShare) "Sohbette paylaşımı kapat" else "Sohbette paylaşımı aç",
                                    tint = if (story.allowShare) Turquoise else Color.White.copy(alpha = 0.72f)
                                )
                            }
                            IconButton(onClick = { statusViewModel.deleteStatus(story.id, onDismiss) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = Color.White)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = Color.White)
                        }
                    }
                }
                if (hasMusic && musicDisplayStyle != MusicDisplayStyle.HIDDEN) {
                    Spacer(modifier = Modifier.height(10.dp))
                    StatusMusicStickerOverlay(
                        title = story.musicTitle,
                        artist = story.musicArtist,
                        artworkUrl = story.musicArtworkUrl,
                        isPlaying = !isViewerPaused,
                        isMuted = isMusicMuted,
                        showMuteToggle = true,
                        displayStyle = musicDisplayStyle,
                        onToggleMute = { isMusicMuted = !isMusicMuted }
                    )
                }
            }

            // Bottom interaction bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (story.authorUid == currentUid) {
                        Surface(
                            onClick = { showViewersSheet = true },
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = strings.viewers, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${maxOf(story.viewsCount.toInt(), views.size)}", color = Color.White)
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (story.allowShare || story.authorUid == currentUid) {
                            Surface(
                                onClick = { showShareSheet = true },
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.testTag("status_share_to_chat_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Sohbette Paylaş", tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Paylaş", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Surface(
                            onClick = { myProfile?.let { statusViewModel.toggleLike(story, it) } },
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isLikedByMe) Color(0xFFFF5C7C) else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${maxOf(story.likesCount.toInt(), likes.size)}", color = Color.White)
                            }
                        }
                        Surface(
                            onClick = { showCommentsSheet = true },
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("status_comments_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = strings.comments, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${maxOf(story.commentsCount.toInt(), comments.size)}", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareSheet) {
        StatusShareToChatSheet(
            story = story,
            chats = chats,
            currentUid = currentUid,
            directoryProfiles = directoryProfiles,
            onSendToChat = { room, note ->
                onShareToChat(room, story, note) { success ->
                    if (success) showShareSheet = false
                }
            },
            onSendToUser = { user, note ->
                onShareToUser(user, story, note) { success ->
                    if (success) showShareSheet = false
                }
            },
            onDismiss = { showShareSheet = false }
        )
    }

    if (showViewersSheet) {
        val viewersListState = rememberLazyListState()
        ModalBottomSheet(onDismissRequest = { showViewersSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("${strings.viewers} (${views.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                if (views.isEmpty()) {
                    Text("-", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(
                        state = viewersListState,
                        modifier = Modifier
                            .height(220.dp)
                            .lazyListScrollbar(viewersListState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(views, key = { it.viewerUid }) { viewer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(viewer.viewerPhotoUrl, viewer.viewerDisplayName, size = 40.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(viewer.viewerDisplayName.ifBlank { viewer.viewerUsername }, style = MaterialTheme.typography.titleSmall)
                                    Text("@${viewer.viewerUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showCommentsSheet) {
        val commentsListState = rememberLazyListState()
        ModalBottomSheet(onDismissRequest = { showCommentsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(16.dp)
            ) {
                Text("${strings.comments} (${comments.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                // Non-playing status preview shown alongside comments
                StatusNonPlayingCommentPreviewCard(story = story)
                if (story.authorUid != currentUid) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Yorumunuz bu durum önizlemesiyle sohbete mesaj olarak da gönderilir.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    state = commentsListState,
                    modifier = Modifier
                        .height(200.dp)
                        .lazyListScrollbar(commentsListState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Row(verticalAlignment = Alignment.Top) {
                            UserAvatar(comment.commenterPhotoUrl, comment.commenterDisplayName, size = 34.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = comment.commenterDisplayName.ifBlank { "@${comment.commenterUsername}" },
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text(strings.writeComment) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_comment_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val me = myProfile
                            val clean = commentText.trim()
                            if (me != null && clean.isNotEmpty()) {
                                statusViewModel.addComment(story, me, clean)
                                if (story.authorUid != currentUid) {
                                    onReplyToChat(story, me, clean)
                                }
                                commentText = ""
                            }
                        },
                        modifier = Modifier.testTag("status_comment_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.send, tint = PrimaryBlue)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatusNonPlayingCommentPreviewCard(story: StatusStory) {
    val bgColor = parseColorSafe(story.backgroundColorHex, PrimaryBlue)
    val fgColor = parseColorSafe(story.textColorHex, Color.White)
    val summaryText = story.textContent.ifBlank {
        story.overlays.joinToString(" ") { it.text }.trim()
    }.ifBlank {
        if (story.pollQuestion.isNotBlank()) "Anket: ${story.pollQuestion}"
        else if (story.statusType == StatusType.VIDEO.name) "Video durumu"
        else if (story.statusType == StatusType.IMAGE.name) "Fotoğraf durumu"
        else "Durum"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("status_non_playing_preview_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                when {
                    story.statusType == StatusType.IMAGE.name && story.mediaUrl.isNotBlank() -> {
                        AsyncImage(
                            model = story.mediaUrl,
                            contentDescription = "Durum önizlemesi",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    story.statusType == StatusType.VIDEO.name -> {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Video önizlemesi",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    else -> {
                        Text(
                            text = summaryText.take(24),
                            color = fgColor,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${story.authorDisplayName.ifBlank { "@${story.authorUsername}" }} • Durum Önizlemesi",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
