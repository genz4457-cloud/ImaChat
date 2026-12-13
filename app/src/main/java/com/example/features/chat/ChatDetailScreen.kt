package com.example.features.chat

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatMessage
import com.example.core.model.ChatRoom
import com.example.core.model.ChatType
import com.example.core.model.MessageType
import com.example.core.model.PublicProfile
import com.example.core.model.StatusType
import com.example.core.model.UiState
import com.example.core.model.UserSettings
import com.example.core.util.ChatBackgroundConfig
import com.example.core.util.ChatBackgroundMode
import com.example.core.util.DateFormatUtils
import com.example.core.util.GifStudioUtils
import com.example.core.util.LocalAppearanceState
import com.example.core.util.MediaUtils
import com.example.core.util.ThemePreferences
import com.example.core.util.VoicePlayerHelper
import com.example.core.util.VoiceRecorderHelper
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GradientIconBadge
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.TonalActionIconButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.lazyListScrollbar
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    chatId: String,
    chatViewModel: ChatViewModel,
    myProfile: PublicProfile?,
    settings: UserSettings,
    themePreferences: ThemePreferences,
    allChats: List<ChatRoom>,
    directoryProfiles: List<PublicProfile>,
    activeStatusAuthorUids: Set<String> = emptySet(),
    myFollowingUids: Set<String> = emptySet(),
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onBlockUser: (PublicProfile) -> Unit,
    onReport: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val activeRoom by chatViewModel.activeChatRoom.collectAsStateWithLifecycle()
    val messagesState by chatViewModel.activeMessages.collectAsStateWithLifecycle()
    val appearanceState by themePreferences.appearanceFlow.collectAsStateWithLifecycle(
        initialValue = LocalAppearanceState()
    )
    val activeBgConfig = appearanceState.chatBackgrounds[chatId]
        ?: appearanceState.chatBackgrounds["GLOBAL"]
        ?: ChatBackgroundConfig()

    LaunchedEffect(chatId) {
        chatViewModel.openChat(chatId)
    }

    val voiceRecorder = remember { VoiceRecorderHelper(context) }
    val voicePlayer = remember { VoicePlayerHelper(context) }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndRelease()
            voicePlayer.stop()
        }
    }

    val uid = chatViewModel.currentUserId
    val room = activeRoom ?: allChats.firstOrNull { it.id == chatId }
    val isSelfChat = room != null && room.chatType == ChatType.DIRECT.name && room.memberUids == listOf(uid)
    val otherUid = if (isSelfChat) null else room?.memberUids?.firstOrNull { it != uid }
    val otherProfile = otherUid?.let { id -> directoryProfiles.firstOrNull { it.uid == id } }

    val isDirectChat = room?.chatType == ChatType.DIRECT.name && !isSelfChat
    val isGroupChat = room?.chatType == ChatType.GROUP.name
    val isGroupAdmin = room != null && uid in room.adminUids
    val isFollowingOther = otherProfile != null && otherProfile.uid in myFollowingUids
    val effectiveWhoCanMessage = when {
        otherProfile == null -> "EVERYONE"
        otherProfile.whoCanMessage.isNotBlank() -> otherProfile.whoCanMessage
        !otherProfile.allowMessageWithoutFollow -> "FOLLOWERS"
        else -> "EVERYONE"
    }
    val isDirectMessagingBlocked = isDirectChat && otherProfile != null && (
        effectiveWhoCanMessage == "NOBODY" ||
            (!otherProfile.allowMessageWithoutFollow && !isFollowingOther)
        )
    val isPrivateDirectNotice = isDirectChat && otherProfile?.privateAccount == true
    val isGroupMessagingBlocked = isGroupChat && room?.onlyAdminsCanMessage == true && !isGroupAdmin
    val canSendMessages = !isDirectMessagingBlocked && !isGroupMessagingBlocked

    val scope = rememberCoroutineScope()
    var inputText by rememberSaveable { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageForMenu by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageIds by remember { mutableStateOf(emptySet<String>()) }
    val isSelectionMode = selectedMessageIds.isNotEmpty()
    var showBatchDeleteDialog by remember { mutableStateOf(false) }
    var showStarredSheet by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showEditSelfChatSheet by remember { mutableStateOf(false) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var reactionsSheetMessageId by remember { mutableStateOf<String?>(null) }
    var messageInfoTargetId by remember { mutableStateOf<String?>(null) }
    var forwardMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var messageSearchQuery by rememberSaveable { mutableStateOf("") }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showEmojiPanel by rememberSaveable { mutableStateOf(false) }
    var showGifSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showGroupMembersSheet by remember { mutableStateOf(false) }
    var showBackgroundSheet by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var reportTargetId by remember { mutableStateOf<Pair<String, String>?>(null) }
    var reportTargetDetails by remember { mutableStateOf("") }
    var transferAdminTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    var previewVideoData by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var capturedCameraUri by remember { mutableStateOf<Uri?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentRoomState by rememberUpdatedState(room)
    val currentProfileState by rememberUpdatedState(myProfile)

    val listState = rememberLazyListState()
    val allMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val starredMessages = remember(allMessages, uid) {
        allMessages.filter { uid in it.starredByUids && !it.deletedForEveryone }
    }
    val activeMyLiveLocations = remember(allMessages, uid) {
        val now = System.currentTimeMillis()
        allMessages.filter {
            it.senderId == uid &&
                it.messageType == MessageType.LOCATION.name &&
                it.locationLive &&
                it.locationActive &&
                !it.deletedForEveryone &&
                (it.locationExpiresAt == null || it.locationExpiresAt.toDate().time > now)
        }
    }

    BackHandler {
        when {
            isSelectionMode -> selectedMessageIds = emptySet()
            showEmojiPanel -> showEmojiPanel = false
            else -> onBack()
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1800L)
            highlightedMessageId = null
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val dataUrl = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri)
                }
                if (dataUrl == null) {
                    Toast.makeText(context, "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                var targetRoom = currentRoomState
                var sender = currentProfileState
                if (targetRoom == null || sender == null) {
                    delay(350L)
                    targetRoom = currentRoomState
                    sender = currentProfileState
                }
                if (targetRoom != null && sender != null) {
                    chatViewModel.sendMediaOrFileMessage(
                        chatRoom = targetRoom,
                        sender = sender,
                        type = MessageType.IMAGE,
                        caption = "",
                        mediaUrl = dataUrl,
                        mediaName = "Fotoğraf"
                    )
                } else {
                    Toast.makeText(context, "Sohbet hazır değil, lütfen tekrar deneyin.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val (copied, durationSec) = withContext(Dispatchers.IO) {
                    val media = MediaUtils.copyMediaToAppCache(context, uri, "video")
                    val dur = MediaUtils.extractVideoDurationSec(context, uri)
                    if (media != null) {
                        val filePath = Uri.parse(media.first).path
                        val smallDataUrl = filePath?.let { path ->
                            MediaUtils.encodeVideoFileToDataUrlIfSmall(File(path))
                        }
                        ((smallDataUrl ?: media.first) to media.second) to dur
                    } else {
                        null to 0L
                    }
                }
                if (copied == null) {
                    Toast.makeText(context, "Video yüklenemedi.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val targetRoom = currentRoomState ?: return@launch
                val sender = currentProfileState ?: return@launch
                chatViewModel.sendMediaOrFileMessage(
                    chatRoom = targetRoom,
                    sender = sender,
                    type = MessageType.VIDEO,
                    caption = "",
                    mediaUrl = copied.first,
                    mediaName = copied.second,
                    durationSec = durationSec.takeIf { it > 0L }
                )
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    MediaUtils.copyMediaToAppCache(context, uri, "doc")
                }
                if (copied == null) {
                    Toast.makeText(context, "Dosya yüklenemedi.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val targetRoom = currentRoomState ?: return@launch
                val sender = currentProfileState ?: return@launch
                chatViewModel.sendMediaOrFileMessage(
                    chatRoom = targetRoom,
                    sender = sender,
                    type = MessageType.FILE,
                    caption = "",
                    mediaUrl = copied.first,
                    mediaName = copied.second
                )
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecordingAudio = voiceRecorder.startRecording()
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            capturedCameraUri = captured
        }
    }

    val launchCameraCapture: () -> Unit = {
        runCatching {
            val photoFile = File(context.cacheDir, "chat_camera_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Kamera başlatılamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(context, "Kamera izni gerekli.", Toast.LENGTH_SHORT).show()
        }
    }

    val openCameraWithPermission: () -> Unit = {
        showEmojiPanel = false
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Mark read whenever messages update
    LaunchedEffect(room, messagesState) {
        val currentRoom = room ?: return@LaunchedEffect
        val msgs = (messagesState as? UiState.Success)?.data ?: return@LaunchedEffect
        chatViewModel.markRead(currentRoom, msgs, settings.readReceiptsEnabled)
    }

    LaunchedEffect(allMessages.size, allMessages.lastOrNull()?.id) {
        if (allMessages.isNotEmpty() && messageSearchQuery.isBlank() && highlightedMessageId == null) {
            listState.animateScrollToItem(allMessages.size - 1)
        }
    }

    val otherUsername = if (isDirectChat) {
        otherProfile?.username ?: (room?.memberSummaries?.get(otherUid)?.get("username") as? String)
    } else null
    val headerTitle = room?.let { resolveChatTitle(it, uid, directoryProfiles, strings.selfChatDefaultTitle) } ?: strings.tabChat
    val othersTyping = room?.typingUids?.any { it != uid } == true
    val partnerHasActiveStatus = isDirectChat && otherUid != null && otherUid in activeStatusAuthorUids
    val headerSubtitle = when {
        othersTyping -> strings.typing
        isSelfChat -> strings.selfChatSubtitle
        room?.chatType == ChatType.GROUP.name -> "Bilgi ve ayarlar için dokunun"
        otherProfile != null -> {
            if (otherProfile.onlineNow) strings.online
            else DateFormatUtils.formatLastSeen(otherProfile.lastSeen)
        }
        else -> ""
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            if (isSelectionMode) {
                val selectedMessages = allMessages.filter { it.id in selectedMessageIds }
                val allSelectedStarred = selectedMessages.isNotEmpty() && selectedMessages.all { uid in it.starredByUids }
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { selectedMessageIds = emptySet() },
                            modifier = Modifier.testTag("selection_clear_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                        }
                    },
                    title = {
                        Text(
                            text = "${selectedMessageIds.size} ${strings.selectedCount}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        if (selectedMessages.size == 1 && !selectedMessages.first().deletedForEveryone) {
                            IconButton(
                                onClick = {
                                    replyTarget = selectedMessages.first()
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_reply_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = strings.reply)
                            }
                        }
                        IconButton(
                            onClick = {
                                chatViewModel.setMessagesStarred(
                                    chatId = chatId,
                                    messageIds = selectedMessageIds.toList(),
                                    starred = !allSelectedStarred
                                )
                                selectedMessageIds = emptySet()
                            },
                            modifier = Modifier.testTag("selection_star_button")
                        ) {
                            Icon(
                                imageVector = if (allSelectedStarred) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                                contentDescription = if (allSelectedStarred) strings.unstarMessage else strings.starMessage,
                                tint = Color(0xFFF59E0B)
                            )
                        }
                        IconButton(
                            onClick = { showBatchDeleteDialog = true },
                            modifier = Modifier.testTag("selection_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = strings.deleteSelected,
                                tint = ErrorRed
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            } else {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    when {
                                        room?.chatType == ChatType.GROUP.name -> showGroupMembersSheet = true
                                        isSelfChat -> showEditSelfChatSheet = true
                                        otherUid != null -> onOpenUserProfile(otherUid)
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("chat_header_info_button")
                        ) {
                            UserAvatar(
                                photoUrl = when {
                                    isSelfChat -> room?.groupPhotoUrl?.ifBlank { myProfile?.photoUrl }
                                    room?.chatType == ChatType.GROUP.name -> room.groupPhotoUrl
                                    else -> otherProfile?.photoUrl
                                },
                                displayName = headerTitle,
                                size = 38.dp,
                                isOnline = isDirectChat && otherProfile?.onlineNow == true,
                                hasUnseenStory = partnerHasActiveStatus
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = headerTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VerifiedAccountBadge(
                                        username = otherUsername,
                                        iconSize = 17.dp
                                    )
                                }
                                if (headerSubtitle.isNotEmpty()) {
                                    Text(
                                        text = headerSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (othersTyping) Turquoise else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        TonalActionIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Mesajlarda Ara",
                            onClick = { showSearchBar = !showSearchBar }
                        )
                        Box {
                            TonalActionIconButton(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Seçenekler",
                                onClick = { showTopMenu = true }
                            )
                            DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("${strings.starredMessages} (${starredMessages.size})") },
                                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B)) },
                                    onClick = { showTopMenu = false; showStarredSheet = true }
                                )
                                if (allMessages.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(strings.selectMessages) },
                                        leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                                        onClick = {
                                            showTopMenu = false
                                            allMessages.lastOrNull()?.let { selectedMessageIds = setOf(it.id) }
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Arka Plan Rengi / Fotoğrafı") },
                                    leadingIcon = { Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = PrimaryBlue) },
                                    onClick = { showTopMenu = false; showBackgroundSheet = true }
                                )
                                if (isSelfChat) {
                                    DropdownMenuItem(
                                        text = { Text(strings.editSelfChat) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = { showTopMenu = false; showEditSelfChatSheet = true }
                                    )
                                } else if (otherProfile != null) {
                                    DropdownMenuItem(
                                        text = { Text("Profili Görüntüle") },
                                        onClick = { showTopMenu = false; onOpenUserProfile(otherProfile.uid) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Kullanıcıyı Engelle") },
                                        leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                        onClick = { showTopMenu = false; onBlockUser(otherProfile) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Kullanıcıyı Raporla") },
                                        leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                        onClick = {
                                            showTopMenu = false
                                            reportTargetDetails = ""
                                            reportTargetId = otherProfile.uid to "USER"
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            ChatBackgroundLayer(
                config = activeBgConfig,
                presetWallpaper = settings.chatWallpaper,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = messageSearchQuery,
                    onValueChange = { messageSearchQuery = it },
                    placeholder = { Text("Mesajlarda ara...") },
                    trailingIcon = {
                        IconButton(onClick = { messageSearchQuery = ""; showSearchBar = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            if (isDirectChat && (isPrivateDirectNotice || isDirectMessagingBlocked)) {
                Surface(
                    color = if (isDirectMessagingBlocked) {
                        ErrorRed.copy(alpha = 0.12f)
                    } else {
                        PurpleAccent.copy(alpha = 0.12f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDirectMessagingBlocked && !isPrivateDirectNotice) {
                                Icons.Rounded.Block
                            } else {
                                Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = if (isDirectMessagingBlocked) ErrorRed else PurpleAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (isPrivateDirectNotice) {
                                Text(
                                    text = strings.privateAccountBanner,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDirectMessagingBlocked) ErrorRed else PurpleAccent
                                )
                            }
                            if (isDirectMessagingBlocked) {
                                Text(
                                    text = strings.messagingDisabledWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }
            }

            if (activeMyLiveLocations.isNotEmpty()) {
                Surface(
                    color = Turquoise.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShareLocation,
                                contentDescription = null,
                                tint = Turquoise,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.liveLocationActive,
                                style = MaterialTheme.typography.labelLarge,
                                color = Turquoise,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = {
                                activeMyLiveLocations.forEach { liveMsg ->
                                    chatViewModel.stopLiveLocation(chatId, liveMsg.id)
                                }
                            }
                        ) {
                            Text(
                                text = strings.stopSharing,
                                color = ErrorRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (val state = messagesState) {
                    is UiState.Loading -> SkeletonListPlaceholder(count = 5)
                    is UiState.Error -> {
                        EmptyStateView(
                            icon = Icons.Rounded.Search,
                            title = "Mesajlar yüklenemedi",
                            subtitle = state.message
                        )
                    }
                    is UiState.Success -> {
                        val trimmedSearch = messageSearchQuery.trim()
                        val filtered = state.data.filter {
                            trimmedSearch.isEmpty() ||
                                it.text.contains(trimmedSearch, ignoreCase = true) ||
                                it.pollQuestion.contains(trimmedSearch, ignoreCase = true)
                        }
                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.AutoMirrored.Rounded.Send,
                                title = "Henüz mesaj yok",
                                subtitle = "İlk mesajı göndererek sohbeti başlatın.",
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .lazyListScrollbar(listState),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(filtered, key = { _, msg -> msg.id }) { idx, msg ->
                                    val prevDate = if (idx > 0) DateFormatUtils.formatDateSeparator(filtered[idx - 1].createdAt) else null
                                    val currDate = DateFormatUtils.formatDateSeparator(msg.createdAt)
                                    if (prevDate != currDate) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = BorderStroke(
                                                    width = 0.8.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                                )
                                            ) {
                                                Text(
                                                    text = currDate,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    val isMine = msg.senderId == uid
                                    val senderProfile = if (isMine) {
                                        myProfile
                                    } else {
                                        directoryProfiles.firstOrNull { it.uid == msg.senderId }
                                    }
                                    val summary = room?.memberSummaries?.get(msg.senderId)
                                    val senderPhotoUrl = senderProfile?.photoUrl?.takeIf { it.isNotBlank() }
                                        ?: (summary?.get("photoUrl") as? String)
                                    val senderDisplayName = senderProfile?.displayName?.takeIf { it.isNotBlank() }
                                        ?: msg.senderName.ifBlank { (summary?.get("displayName") as? String) ?: "Kullanıcı" }
                                    val senderUsername = senderProfile?.username
                                        ?: (summary?.get("username") as? String)
                                    val senderOnline = !isMine && isDirectChat && (senderProfile?.onlineNow == true)

                                    val isSelected = msg.id in selectedMessageIds
                                    val isStarred = uid in msg.starredByUids
                                    val isHighlighted = highlightedMessageId == msg.id
                                    val rowBgColor by animateColorAsState(
                                        targetValue = when {
                                            isSelected -> PrimaryBlue.copy(alpha = 0.14f)
                                            isHighlighted -> Color(0xFFF59E0B).copy(alpha = 0.18f)
                                            else -> Color.Transparent
                                        },
                                        label = "msg_row_bg"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(rowBgColor)
                                            .then(
                                                if (isSelectionMode) {
                                                    Modifier.clickable {
                                                        selectedMessageIds = if (isSelected) {
                                                            selectedMessageIds - msg.id
                                                        } else {
                                                            selectedMessageIds + msg.id
                                                        }
                                                    }
                                                } else Modifier
                                            )
                                            .padding(horizontal = if (isSelectionMode) 4.dp else 0.dp, vertical = 2.dp)
                                    ) {
                                        SwipeToReplyMessageContainer(
                                            enabled = !isSelectionMode && !msg.deletedForEveryone && canSendMessages,
                                            onSwipeReply = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                replyTarget = msg
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (isSelectionMode) {
                                                    Icon(
                                                        imageVector = if (isSelected) {
                                                            Icons.Rounded.CheckCircle
                                                        } else {
                                                            Icons.Rounded.RadioButtonUnchecked
                                                        },
                                                        contentDescription = null,
                                                        tint = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier
                                                            .padding(end = 6.dp)
                                                            .size(22.dp)
                                                    )
                                                }
                                                Box(modifier = Modifier.weight(1f)) {
                                                    MessageBubble(
                                                        message = msg,
                                                        currentUid = uid,
                                                        isMine = isMine,
                                                        isGroup = room?.chatType == ChatType.GROUP.name,
                                                        senderPhotoUrl = senderPhotoUrl,
                                                        senderDisplayName = senderDisplayName,
                                                        senderUsername = senderUsername,
                                                        senderOnline = senderOnline,
                                                        isStarred = isStarred,
                                                        isPlayingAudio = playingMessageId == msg.id,
                                                        onSenderAvatarClick = {
                                                            if (!isMine && msg.senderId.isNotBlank()) {
                                                                onOpenUserProfile(msg.senderId)
                                                            }
                                                        },
                                                        onPlayToggle = {
                                                            val isNowPlaying = voicePlayer.togglePlay(
                                                                key = msg.id,
                                                                mediaUrl = msg.mediaUrl,
                                                                onCompletion = { playingMessageId = null },
                                                                onError = { playingMessageId = null }
                                                            )
                                                            playingMessageId = if (isNowPlaying) msg.id else null
                                                        },
                                                        onVotePoll = { optIndex ->
                                                            chatViewModel.votePoll(chatId, msg, optIndex)
                                                        },
                                                        onOpenImage = { url -> previewImageUrl = url },
                                                        onOpenVideo = { url, title -> previewVideoData = url to title },
                                                        onOpenMedia = { url ->
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {
                                                            }
                                                        },
                                                        onOpenMap = { lat, lng, label ->
                                                            val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
                                                            val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                                                            try {
                                                                context.startActivity(mapIntent)
                                                            } catch (_: Exception) {
                                                                try {
                                                                    val webUri = Uri.parse("https://maps.google.com/?q=$lat,$lng")
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                                                                } catch (_: Exception) {
                                                                }
                                                            }
                                                        },
                                                        onStopLiveLocation = {
                                                            chatViewModel.stopLiveLocation(chatId, msg.id)
                                                        },
                                                        onReactionsClick = {
                                                            reactionsSheetMessageId = msg.id
                                                        },
                                                        onTap = {
                                                            if (isSelectionMode) {
                                                                selectedMessageIds = if (isSelected) {
                                                                    selectedMessageIds - msg.id
                                                                } else {
                                                                    selectedMessageIds + msg.id
                                                                }
                                                            } else {
                                                                selectedMessageForMenu = msg
                                                            }
                                                        },
                                                        onLongPress = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            selectedMessageIds = if (isSelected) {
                                                                selectedMessageIds - msg.id
                                                            } else {
                                                                selectedMessageIds + msg.id
                                                            }
                                                        }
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

            if (canSendMessages) {
                // Reply or Edit bar
                AnimatedVisibility(visible = replyTarget != null || editingMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .background(PrimaryBlue, RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (editingMessage != null) "Mesajı düzenle" else "${replyTarget?.senderName} yanıtlanıyor",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrimaryBlue
                                )
                                val replyPreviewText = editingMessage?.text ?: replyTarget?.let { target ->
                                    target.text.ifBlank {
                                        when (target.messageType) {
                                            MessageType.IMAGE.name -> "📷 ${strings.photo}"
                                            MessageType.VIDEO.name -> "🎥 ${strings.video}"
                                            MessageType.AUDIO.name -> "🎤 Sesli mesaj"
                                            MessageType.FILE.name -> "📎 ${target.mediaName.ifBlank { strings.file }}"
                                            MessageType.POLL.name -> "📊 ${target.pollQuestion}"
                                            MessageType.LOCATION.name -> "📍 ${target.locationTitle.ifBlank { strings.location }}"
                                            MessageType.GIF.name -> "🎞️ GIF"
                                            MessageType.STATUS_SHARE.name -> "📖 Paylaşılan durum"
                                            MessageType.STATUS_REPLY.name -> "💬 Durum yanıtı"
                                            else -> ""
                                        }
                                    }
                                } ?: ""
                                Text(
                                    text = replyPreviewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                replyTarget = null
                                editingMessage = null
                                inputText = ""
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "İptal")
                            }
                        }
                    }
                }

                // Input bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            showEmojiPanel = false
                                            showAttachmentSheet = true
                                        }
                                        .testTag("chat_attach_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AttachFile,
                                        contentDescription = "Ek Ekle",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = openCameraWithPermission)
                                        .testTag("chat_camera_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.PhotoCamera,
                                        contentDescription = "Kamera",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val next = !showEmojiPanel
                                            showEmojiPanel = next
                                            if (next) keyboardController?.hide()
                                        }
                                        .testTag("chat_emoji_toggle_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (showEmojiPanel) Icons.Rounded.Keyboard else Icons.Rounded.EmojiEmotions,
                                        contentDescription = if (showEmojiPanel) "Klavye" else "Emoji Seçici",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (inputText.isEmpty()) {
                                        Text(
                                            text = if (isRecordingAudio) strings.recordingVoice else strings.writeMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = inputText,
                                        onValueChange = {
                                            inputText = it
                                            if (room != null) {
                                                chatViewModel.onTypingChanged(room.id, it.isNotBlank())
                                            }
                                        },
                                        maxLines = 5,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(PrimaryBlue),
                                        keyboardOptions = KeyboardOptions(
                                            imeAction = if (settings.enterToSend) ImeAction.Send else ImeAction.Default
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                val r = room ?: return@KeyboardActions
                                                val me = myProfile ?: return@KeyboardActions
                                                if (inputText.isNotBlank()) {
                                                    val editing = editingMessage
                                                    if (editing != null) {
                                                        chatViewModel.editMessage(r.id, editing.id, inputText)
                                                        editingMessage = null
                                                    } else {
                                                        chatViewModel.sendTextMessage(r, me, inputText, replyTarget)
                                                        replyTarget = null
                                                    }
                                                    inputText = ""
                                                }
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    showEmojiPanel = false
                                                }
                                            }
                                            .testTag("chat_message_input")
                                    )
                                }
                            }

                        Spacer(modifier = Modifier.width(4.dp))

                        if (inputText.isBlank()) {
                            Surface(
                                onClick = {
                                    val r = room ?: return@Surface
                                    val me = myProfile ?: return@Surface
                                    if (isRecordingAudio) {
                                        isRecordingAudio = false
                                        val result = voiceRecorder.stopRecording()
                                        if (result != null) {
                                            val (file, durationSec) = result
                                            val encoded = MediaUtils.encodeAudioFileToDataUrl(file) ?: file.toURI().toString()
                                            chatViewModel.sendMediaOrFileMessage(
                                                chatRoom = r,
                                                sender = me,
                                                type = MessageType.AUDIO,
                                                caption = "",
                                                mediaUrl = encoded,
                                                mediaName = "Sesli Mesaj",
                                                durationSec = durationSec
                                            )
                                        }
                                    } else {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            isRecordingAudio = voiceRecorder.startRecording()
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_voice_record_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                if (isRecordingAudio) listOf(ErrorRed, PurpleAccent)
                                                else listOf(Turquoise, PrimaryBlue)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isRecordingAudio) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = if (isRecordingAudio) "Kaydı Durdur" else "Ses Kaydet",
                                        tint = Color.White
                                    )
                                }
                            }
                        } else {
                            Surface(
                                onClick = {
                                    val r = room ?: return@Surface
                                    val me = myProfile ?: return@Surface
                                    val editing = editingMessage
                                    if (editing != null) {
                                        chatViewModel.editMessage(r.id, editing.id, inputText)
                                        editingMessage = null
                                    } else {
                                        chatViewModel.sendTextMessage(r, me, inputText, replyTarget)
                                        replyTarget = null
                                    }
                                    inputText = ""
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_send_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Gönder",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                        }
                        AnimatedVisibility(visible = showEmojiPanel) {
                            ChatEmojiPanel(
                                onEmojiSelected = { emoji ->
                                    inputText += emoji
                                    room?.let { chatViewModel.onTypingChanged(it.id, true) }
                                },
                                onBackspace = {
                                    if (inputText.isNotEmpty()) {
                                        inputText = deleteLastGrapheme(inputText)
                                        room?.let { chatViewModel.onTypingChanged(it.id, inputText.isNotBlank()) }
                                    }
                                },
                                onClose = { showEmojiPanel = false }
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isGroupMessagingBlocked) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isGroupMessagingBlocked) strings.onlyAdminsCanMessageNotice else strings.messagingDisabledWarning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorRed,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            }
        }
    }

    if (showAttachmentSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachmentSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Paylaşım Seç", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttachmentOption(Icons.Rounded.PhotoLibrary, strings.photo, listOf(PrimaryBlue, Turquoise)) {
                        showAttachmentSheet = false
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachmentOption(Icons.Rounded.VideoLibrary, strings.video, listOf(PurpleAccent, Color(0xFFE056FD))) {
                        showAttachmentSheet = false
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    AttachmentOption(Icons.Rounded.FolderOpen, strings.file, listOf(Turquoise, Color(0xFF10B981))) {
                        showAttachmentSheet = false
                        filePicker.launch(arrayOf("*/*"))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttachmentOption(Icons.Rounded.GifBox, "GIF", listOf(PurpleAccent, PrimaryBlue)) {
                        showAttachmentSheet = false
                        showGifSheet = true
                    }
                    AttachmentOption(Icons.Rounded.LocationOn, strings.location, listOf(Color(0xFF10B981), Turquoise)) {
                        showAttachmentSheet = false
                        showLocationSheet = true
                    }
                    AttachmentOption(Icons.Rounded.Poll, strings.poll, listOf(Color(0xFF6366F1), PrimaryBlue)) {
                        showAttachmentSheet = false
                        showPollDialog = true
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showGifSheet && room != null && myProfile != null) {
        ChatGifSheet(
            onDismiss = { showGifSheet = false },
            onSendGif = { gifDataUrl, caption, fileName ->
                chatViewModel.sendMediaOrFileMessage(
                    chatRoom = room,
                    sender = myProfile,
                    type = MessageType.GIF,
                    caption = caption,
                    mediaUrl = gifDataUrl,
                    mediaName = fileName
                )
                replyTarget = null
                showGifSheet = false
            }
        )
    }

    if (showEditSelfChatSheet && isSelfChat && room != null) {
        EditSelfChatSheet(
            currentTitle = headerTitle,
            currentPhotoUrl = room.groupPhotoUrl.ifBlank { myProfile?.photoUrl.orEmpty() },
            myDefaultPhotoUrl = myProfile?.photoUrl.orEmpty(),
            onDismiss = { showEditSelfChatSheet = false },
            onSave = { newTitle, newPhotoUrl ->
                val me = myProfile ?: PublicProfile(
                    uid = uid,
                    username = "kullanici",
                    usernameLower = "kullanici",
                    displayName = "Kullanıcı",
                    onlineNow = true
                )
                chatViewModel.updateSelfChatProfile(
                    currentProfile = me,
                    title = newTitle,
                    photoUrl = newPhotoUrl,
                    defaultTitle = strings.selfChatDefaultTitle
                )
                showEditSelfChatSheet = false
            }
        )
    }

    if (showLocationSheet && room != null && myProfile != null) {
        LocationPickerSheet(
            onDismiss = { showLocationSheet = false },
            onShareLocation = { lat, lng, title, address, isLive, durationMins ->
                chatViewModel.sendLocationMessage(
                    context = context,
                    chatRoom = room,
                    sender = myProfile,
                    latitude = lat,
                    longitude = lng,
                    title = title,
                    address = address,
                    isLive = isLive,
                    durationMinutes = durationMins,
                    replyTo = replyTarget
                )
                replyTarget = null
            }
        )
    }

    if (showStarredSheet) {
        StarredMessagesSheet(
            starredMessages = starredMessages,
            resolveSenderPhoto = { senderUid ->
                if (senderUid == uid) myProfile?.photoUrl
                else directoryProfiles.firstOrNull { it.uid == senderUid }?.photoUrl
                    ?: (room?.memberSummaries?.get(senderUid)?.get("photoUrl") as? String)
            },
            onDismiss = { showStarredSheet = false },
            onJumpToMessage = { targetMsg ->
                showStarredSheet = false
                messageSearchQuery = ""
                showSearchBar = false
                val targetIndex = allMessages.indexOfFirst { it.id == targetMsg.id }
                if (targetIndex >= 0) {
                    highlightedMessageId = targetMsg.id
                    scope.launch {
                        listState.animateScrollToItem(targetIndex)
                    }
                }
            },
            onUnstarMessage = { targetMsg ->
                chatViewModel.toggleStarMessage(chatId, targetMsg)
            }
        )
    }

    if (showBatchDeleteDialog && selectedMessageIds.isNotEmpty()) {
        val selectedList = allMessages.filter { it.id in selectedMessageIds }
        val mineDeletableIds = selectedList.filter { it.senderId == uid && !it.deletedForEveryone }.map { it.id }
        AlertDialog(
            onDismissRequest = { showBatchDeleteDialog = false },
            title = { Text(strings.deleteSelected) },
            text = {
                Text("${selectedList.size} mesaj seçildi. Nasıl silmek istersiniz?")
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    if (mineDeletableIds.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                chatViewModel.deleteMessagesForEveryone(chatId, mineDeletableIds)
                                val othersIds = selectedList.filter { it.id !in mineDeletableIds }.map { it.id }
                                if (othersIds.isNotEmpty()) {
                                    chatViewModel.deleteMessagesForMe(chatId, othersIds)
                                }
                                selectedMessageIds = emptySet()
                                showBatchDeleteDialog = false
                            }
                        ) {
                            Text(
                                text = if (mineDeletableIds.size == selectedList.size) {
                                    strings.deleteForEveryone
                                } else {
                                    "${strings.deleteForEveryone} (${mineDeletableIds.size})"
                                },
                                color = ErrorRed
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            chatViewModel.deleteMessagesForMe(chatId, selectedList.map { it.id })
                            selectedMessageIds = emptySet()
                            showBatchDeleteDialog = false
                        }
                    ) {
                        Text(strings.deleteForMe)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (selectedMessageForMenu != null) {
        val rawMsg = selectedMessageForMenu!!
        val msg = allMessages.firstOrNull { it.id == rawMsg.id } ?: rawMsg
        val isMine = msg.senderId == uid
        val isStarred = uid in msg.starredByUids
        val myMenuReactions = parseUserReactionEmojis(msg.reactions[uid])
        ModalBottomSheet(onDismissRequest = { selectedMessageForMenu = null }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("👍", "❤️", "😂", "😮", "😢", "🔥", "👏").forEach { emoji ->
                        val reacted = emoji in myMenuReactions
                        Surface(
                            onClick = {
                                chatViewModel.toggleReaction(chatId, msg, emoji)
                            },
                            shape = CircleShape,
                            color = if (reacted) PrimaryBlue.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (reacted) BorderStroke(1.5.dp, PrimaryBlue) else null,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
                // Quick delivery & read summary strip inside message menu
                val otherReaders = msg.readByUids.filter { it != msg.senderId }
                val otherDelivered = msg.deliveredToUids.filter { it != msg.senderId }
                val quickStatusText = when {
                    otherReaders.isNotEmpty() -> {
                        val firstReadTs = otherReaders.mapNotNull { msg.readAtBy[it] }.maxByOrNull { it.seconds }
                        if (firstReadTs != null) "Görüldü: ${DateFormatUtils.formatFullDateTime(firstReadTs)}"
                        else "Görüldü (${otherReaders.size})"
                    }
                    otherDelivered.isNotEmpty() -> {
                        val firstDelTs = otherDelivered.mapNotNull { msg.deliveredAtBy[it] }.maxByOrNull { it.seconds }
                        if (firstDelTs != null) "İletildi: ${DateFormatUtils.formatFullDateTime(firstDelTs)}"
                        else "İletildi (${otherDelivered.size})"
                    }
                    else -> "Gönderildi: ${DateFormatUtils.formatFullDateTime(msg.createdAt)}"
                }
                Surface(
                    onClick = {
                        messageInfoTargetId = msg.id
                        selectedMessageForMenu = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("message_info_summary_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (otherReaders.isNotEmpty() || otherDelivered.isNotEmpty()) {
                                    Icons.Rounded.DoneAll
                                } else {
                                    Icons.Rounded.Done
                                },
                                contentDescription = null,
                                tint = if (otherReaders.isNotEmpty()) Turquoise else PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = quickStatusText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Gönderilme, iletilme ve görülme detayları",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Mesaj Bilgisi",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("Mesaj Bilgisi") },
                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null, tint = PrimaryBlue) },
                    onClick = {
                        messageInfoTargetId = msg.id
                        selectedMessageForMenu = null
                    },
                    modifier = Modifier.testTag("message_info_menu_item")
                )
                if (msg.reactions.isNotEmpty()) {
                    DropdownMenuItem(
                        text = { Text(strings.reactionsTitle) },
                        leadingIcon = { Icon(Icons.Rounded.AddReaction, contentDescription = null, tint = PrimaryBlue) },
                        onClick = {
                            reactionsSheetMessageId = msg.id
                            selectedMessageForMenu = null
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.reply) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null) },
                    onClick = {
                        replyTarget = msg
                        selectedMessageForMenu = null
                    }
                )
                if (!msg.deletedForEveryone) {
                    DropdownMenuItem(
                        text = { Text(if (isStarred) strings.unstarMessage else strings.starMessage) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isStarred) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B)
                            )
                        },
                        onClick = {
                            chatViewModel.toggleStarMessage(chatId, msg)
                            selectedMessageForMenu = null
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.selectMessages) },
                    leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                    onClick = {
                        selectedMessageIds = setOf(msg.id)
                        selectedMessageForMenu = null
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.forward) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Forward, contentDescription = null) },
                    onClick = {
                        forwardMessageTarget = msg
                        selectedMessageForMenu = null
                    }
                )
                if (isMine && !msg.deletedForEveryone && msg.messageType == MessageType.TEXT.name) {
                    DropdownMenuItem(
                        text = { Text(strings.edit) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            editingMessage = msg
                            inputText = msg.text
                            selectedMessageForMenu = null
                        }
                    )
                }
                if (isMine && !msg.deletedForEveryone) {
                    DropdownMenuItem(
                        text = { Text(strings.deleteForEveryone, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            chatViewModel.deleteForEveryone(chatId, msg.id)
                            selectedMessageForMenu = null
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.deleteForMe) },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                    onClick = {
                        chatViewModel.deleteForMe(chatId, msg.id)
                        selectedMessageForMenu = null
                    }
                )
                if (!isMine) {
                    DropdownMenuItem(
                        text = { Text(strings.report) },
                        leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                        onClick = {
                            reportTargetDetails = "Gönderen UID: ${msg.senderId} | Gönderen: ${msg.senderName} | Mesaj: ${msg.text.take(180)}"
                            reportTargetId = msg.id to "MESSAGE"
                            selectedMessageForMenu = null
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (messageInfoTargetId != null) {
        val liveMsg = allMessages.firstOrNull { it.id == messageInfoTargetId }
        if (liveMsg == null) {
            messageInfoTargetId = null
        } else {
            ChatMessageInfoSheet(
                message = liveMsg,
                room = room,
                currentUid = uid,
                myProfile = myProfile,
                directoryProfiles = directoryProfiles,
                onOpenProfile = { targetUid ->
                    messageInfoTargetId = null
                    if (targetUid != uid) {
                        onOpenUserProfile(targetUid)
                    }
                },
                onDismiss = { messageInfoTargetId = null }
            )
        }
    }

    if (reactionsSheetMessageId != null) {
        val liveMsg = allMessages.firstOrNull { it.id == reactionsSheetMessageId }
        if (liveMsg == null) {
            reactionsSheetMessageId = null
        } else {
            MessageReactionsSheet(
                message = liveMsg,
                currentUid = uid,
                myProfile = myProfile,
                directoryProfiles = directoryProfiles,
                memberSummaries = room?.memberSummaries.orEmpty(),
                onToggleReaction = { emoji ->
                    chatViewModel.toggleReaction(chatId, liveMsg, emoji)
                },
                onOpenProfile = { targetUid ->
                    reactionsSheetMessageId = null
                    if (targetUid != uid) {
                        onOpenUserProfile(targetUid)
                    }
                },
                onDismiss = { reactionsSheetMessageId = null }
            )
        }
    }

    if (forwardMessageTarget != null) {
        val targetMsg = forwardMessageTarget!!
        AlertDialog(
            onDismissRequest = { forwardMessageTarget = null },
            title = { Text("Mesajı İlet") },
            text = {
                val forwardListState = rememberLazyListState()
                LazyColumn(
                    state = forwardListState,
                    modifier = Modifier
                        .height(260.dp)
                        .lazyListScrollbar(forwardListState)
                ) {
                    itemsIndexed(allChats.filter { it.id != chatId }) { _, targetRoom ->
                        val name = resolveChatTitle(targetRoom, uid, directoryProfiles)
                        Surface(
                            onClick = {
                                myProfile?.let { chatViewModel.forwardMessage(targetRoom, it, targetMsg) }
                                forwardMessageTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardMessageTarget = null }) { Text(strings.close) }
            }
        )
    }

    if (showPollDialog && room != null && myProfile != null) {
        CreatePollSheet(
            onDismiss = { showPollDialog = false },
            onCreatePoll = { question, options, allowMultiple, durationMinutes ->
                chatViewModel.sendPollMessage(
                    chatRoom = room,
                    sender = myProfile,
                    question = question,
                    options = options,
                    allowMultiple = allowMultiple,
                    durationMinutes = durationMinutes,
                    replyTo = replyTarget
                )
                replyTarget = null
                showPollDialog = false
            }
        )
    }

    if (showGroupMembersSheet && room != null) {
        val isAdmin = uid in room.adminUids
        val nonMembers = directoryProfiles.filter { it.uid !in room.memberUids }
        var isEditingInfo by remember(room.id) { mutableStateOf(false) }
        var editName by remember(room.groupName) { mutableStateOf(room.groupName) }
        var editDescription by remember(room.groupDescription) { mutableStateOf(room.groupDescription) }
        var editPhotoUrl by remember(room.groupPhotoUrl) { mutableStateOf(room.groupPhotoUrl) }
        val groupPhotoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val newUrl = withContext(Dispatchers.IO) {
                        MediaUtils.compressImageUriToDataUrl(context, uri, maxDimension = 512)
                    }
                    if (newUrl != null) {
                        editPhotoUrl = newUrl
                        chatViewModel.updateGroupDetails(
                            chatRoom = room,
                            groupName = editName.ifBlank { room.groupName },
                            groupDescription = editDescription,
                            groupPhotoUrl = newUrl
                        )
                    } else {
                        Toast.makeText(context, "Grup fotoğrafı yüklenemedi.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        val sheetScrollState = rememberScrollState()

        ModalBottomSheet(onDismissRequest = { showGroupMembersSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScrollbar(sheetScrollState)
                    .verticalScroll(sheetScrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        UserAvatar(
                            photoUrl = editPhotoUrl.ifBlank { room.groupPhotoUrl },
                            displayName = room.groupName.ifBlank { "Grup" },
                            size = 68.dp
                        )
                        if (isAdmin) {
                            Surface(
                                onClick = {
                                    groupPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = CircleShape,
                                color = PrimaryBlue,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = strings.groupPhotoSelect,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.groupName.ifBlank { "Grup Sohbeti" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${room.memberUids.size} üye",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (room.groupDescription.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = room.groupDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isAdmin) {
                        IconButton(onClick = { isEditingInfo = !isEditingInfo }) {
                            Icon(
                                imageVector = if (isEditingInfo) Icons.Rounded.Close else Icons.Rounded.Edit,
                                contentDescription = strings.edit,
                                tint = PrimaryBlue
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isAdmin && isEditingInfo) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it.take(80) },
                            label = { Text(strings.groupName) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editDescription,
                            onValueChange = { editDescription = it.take(300) },
                            label = { Text(strings.groupDescriptionLabel) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    groupPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.photo, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    chatViewModel.updateGroupDetails(room, editName, editDescription, editPhotoUrl)
                                    isEditingInfo = false
                                },
                                enabled = editName.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.save)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isAdmin) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = strings.everyoneCanMessage,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.everyoneCanMessageSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = !room.onlyAdminsCanMessage,
                                onCheckedChange = { everyoneAllowed ->
                                    chatViewModel.setOnlyAdminsCanMessage(room, !everyoneAllowed)
                                }
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = if (room.onlyAdminsCanMessage) ErrorRed else Turquoise,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (room.onlyAdminsCanMessage) {
                                    strings.onlyAdminsCanMessageNotice
                                } else {
                                    strings.everyoneCanMessage
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = {
                        showGroupMembersSheet = false
                        showBackgroundSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_settings_background_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Grup Arka Planı (Renk / Fotoğraf)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when (activeBgConfig.mode) {
                                    ChatBackgroundMode.IMAGE -> "Özel fotoğraf ayarlı"
                                    ChatBackgroundMode.COLOR -> "Özel arka plan rengi ayarlı"
                                    else -> "Varsayılan görünüm"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Grup Üyeleri (${room.memberUids.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                room.memberUids.forEach { memberUid ->
                    val p = directoryProfiles.firstOrNull { it.uid == memberUid }
                    val name = p?.displayName ?: (room.memberSummaries[memberUid]?.get("displayName") as? String) ?: "Üye"
                    val memberUsername = p?.username ?: (room.memberSummaries[memberUid]?.get("username") as? String)
                    val memberIsAdmin = memberUid in room.adminUids
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = memberUid != uid) {
                                showGroupMembersSheet = false
                                onOpenUserProfile(memberUid)
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            UserAvatar(p?.photoUrl, name, size = 38.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VerifiedAccountBadge(username = memberUsername, iconSize = 16.dp)
                                }
                                if (memberIsAdmin) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PrimaryBlue.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = strings.adminBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrimaryBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (isAdmin && memberUid != uid) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { transferAdminTarget = memberUid to name }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = strings.transferAdmin,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.transferAdmin, style = MaterialTheme.typography.labelMedium)
                                }
                                IconButton(onClick = { chatViewModel.removeGroupMember(room, memberUid) }) {
                                    Icon(Icons.Rounded.PersonRemove, contentDescription = "Üyeyi çıkar")
                                }
                            }
                        }
                    }
                }
                if (isAdmin && nonMembers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Üye Ekle", style = MaterialTheme.typography.labelLarge, color = PrimaryBlue)
                    Spacer(modifier = Modifier.height(6.dp))
                    nonMembers.take(5).forEach { candidate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { chatViewModel.addGroupMember(room, candidate) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UserAvatar(candidate.photoUrl, candidate.displayName, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("${candidate.displayName} (@${candidate.username})")
                            }
                            Icon(Icons.Rounded.PersonAdd, contentDescription = "Ekle", tint = PrimaryBlue)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (transferAdminTarget != null && room != null) {
        val (targetUid, targetName) = transferAdminTarget!!
        AlertDialog(
            onDismissRequest = { transferAdminTarget = null },
            title = { Text(strings.transferAdminConfirmTitle) },
            text = {
                Text(
                    "Yöneticilik yetkisi tamamen $targetName kullanıcısına aktarılacak ve sizin yöneticilik yetkiniz kaldırılacaktır. Devam etmek istiyor musunuz?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        chatViewModel.transferGroupAdmin(room, targetUid, targetName)
                        transferAdminTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text(strings.transferAdmin)
                }
            },
            dismissButton = {
                TextButton(onClick = { transferAdminTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    if (reportTargetId != null) {
        val (targetId, targetType) = reportTargetId!!
        var reason by remember { mutableStateOf("Uygunsuz içerik") }
        AlertDialog(
            onDismissRequest = { reportTargetId = null },
            title = { Text("Raporla") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rapor nedeni") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReport(targetId, targetType, reason, reportTargetDetails)
                    reportTargetDetails = ""
                    reportTargetId = null
                }) { Text("Gönder") }
            },
            dismissButton = {
                TextButton(onClick = {
                    reportTargetDetails = ""
                    reportTargetId = null
                }) { Text("İptal") }
            }
        )
    }

    if (previewImageUrl != null) {
        Dialog(
            onDismissRequest = { previewImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { previewImageUrl = null },
                contentAlignment = Alignment.Center
            ) {
                val previewModel = remember(previewImageUrl) {
                    GifStudioUtils.toCoilGifModel(previewImageUrl!!)
                }
                AsyncImage(
                    model = previewModel,
                    contentDescription = strings.photo,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { previewImageUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = Color.White)
                }
            }
        }
    }

    previewVideoData?.let { (videoUrl, videoTitle) ->
        InAppVideoPlayerDialog(
            videoUrl = videoUrl,
            videoTitle = videoTitle,
            onDismiss = { previewVideoData = null }
        )
    }

    capturedCameraUri?.let { photoUri ->
        ChatCameraCropDialog(
            photoUri = photoUri,
            onSend = { dataUrl, caption ->
                capturedCameraUri = null
                val targetRoom = currentRoomState
                val sender = currentProfileState
                if (targetRoom != null && sender != null) {
                    chatViewModel.sendMediaOrFileMessage(
                        chatRoom = targetRoom,
                        sender = sender,
                        type = MessageType.IMAGE,
                        caption = caption,
                        mediaUrl = dataUrl,
                        mediaName = "Kamera Fotoğrafı"
                    )
                } else {
                    Toast.makeText(context, "Sohbet hazır değil, lütfen tekrar deneyin.", Toast.LENGTH_SHORT).show()
                }
            },
            onRetake = {
                capturedCameraUri = null
                openCameraWithPermission()
            },
            onCancel = {
                capturedCameraUri = null
            }
        )
    }

    if (showBackgroundSheet) {
        ChatBackgroundPickerSheet(
            title = if (isGroupChat) "Grup Arka Planı" else "Sohbet Arka Planı",
            currentConfig = activeBgConfig,
            presetWallpaper = settings.chatWallpaper,
            onSelectColor = { primaryArgb, secondaryArgb ->
                scope.launch {
                    themePreferences.setChatBackgroundColor(chatId, primaryArgb, secondaryArgb)
                }
            },
            onSelectImageUri = { uri ->
                scope.launch {
                    themePreferences.saveChatBackgroundImage(chatId, uri)
                }
            },
            onUpdateOverlayDim = { dim ->
                scope.launch {
                    themePreferences.setChatBackgroundOverlayDim(chatId, dim)
                }
            },
            onResetDefault = {
                scope.launch {
                    themePreferences.resetChatBackground(chatId)
                }
            },
            onDismiss = { showBackgroundSheet = false }
        )
    }
}

@Composable
private fun SwipeToReplyMessageContainer(
    enabled: Boolean,
    onSwipeReply: () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxOffsetPx = with(density) { 74.dp.toPx() }
    val triggerThresholdPx = with(density) { 48.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var triggeredThisSwipe by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        val progress = (offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
        if (offsetX.value > 4f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .alpha(progress)
                    .scale(0.65f + (0.35f * progress))
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .draggable(
                    enabled = enabled,
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetX.value + delta).coerceIn(0f, maxOffsetPx)
                            offsetX.snapTo(next)
                            if (next >= triggerThresholdPx && !triggeredThisSwipe) {
                                triggeredThisSwipe = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                    onDragStopped = {
                        val shouldReply = offsetX.value >= triggerThresholdPx
                        triggeredThisSwipe = false
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                        if (shouldReply) {
                            onSwipeReply()
                        }
                    }
                )
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    currentUid: String,
    isMine: Boolean,
    isGroup: Boolean,
    senderPhotoUrl: String?,
    senderDisplayName: String,
    senderUsername: String?,
    senderOnline: Boolean,
    isStarred: Boolean,
    isPlayingAudio: Boolean,
    onSenderAvatarClick: () -> Unit,
    onPlayToggle: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenVideo: (String, String) -> Unit,
    onOpenMedia: (String) -> Unit,
    onOpenMap: (Double, Double, String) -> Unit,
    onStopLiveLocation: () -> Unit,
    onReactionsClick: () -> Unit,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )
    val outgoingBrush = Brush.linearGradient(
        colors = listOf(PrimaryBlue, Color(0xFF1A5FD9))
    )
    val incomingColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderStroke = if (isMine) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    } else {
        BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.58f)
            else MaterialTheme.colorScheme.outline
        )
    }
    val contentColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val baseBodySp = MaterialTheme.typography.bodyLarge.fontSize.let {
        if (it.isSp) it.value else 15f
    }
    val messageTextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = (baseBodySp + 2.4f).sp,
        lineHeight = (baseBodySp + 9.0f).sp,
        fontWeight = FontWeight.Normal
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            UserAvatar(
                photoUrl = senderPhotoUrl,
                displayName = senderDisplayName,
                size = 34.dp,
                isOnline = senderOnline,
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSenderAvatarClick)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            Surface(
                color = if (isMine) Color.Transparent else incomingColor,
                shape = bubbleShape,
                shadowElevation = if (isMine) 4.dp else 2.5.dp,
                border = borderStroke,
                modifier = Modifier
                    .widthIn(min = 104.dp, max = 300.dp)
                    .combinedClickable(
                        onClick = onTap,
                        onLongClick = onLongPress
                    )
            ) {
                Box(
                    modifier = if (isMine) {
                        Modifier.background(outgoingBrush)
                    } else {
                        Modifier
                    }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)) {
                        if (isGroup && !isMine) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 3.dp)
                            ) {
                                Text(
                                    text = senderDisplayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Turquoise,
                                    fontWeight = FontWeight.Bold
                                )
                                VerifiedAccountBadge(
                                    username = senderUsername,
                                    iconSize = 14.dp,
                                    forceDarkSurface = isDark
                                )
                            }
                        }
                        if (message.forwardedFrom.isNotBlank()) {
                            Text(
                                text = "İletildi • ${message.forwardedFrom}",
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = contentColor.copy(alpha = 0.82f),
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        if (message.replyToText.isNotBlank()) {
                            Surface(
                                color = if (isMine) {
                                    Color.White.copy(alpha = 0.16f)
                                } else {
                                    PrimaryBlue.copy(alpha = 0.11f)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.5.dp)
                                            .height(30.dp)
                                            .background(
                                                color = if (isMine) Turquoise else PrimaryBlue,
                                                shape = RoundedCornerShape(2.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = message.replyToSenderName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isMine) Color.White else PrimaryBlue
                                        )
                                        Text(
                                            text = message.replyToText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = contentColor.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (message.deletedForEveryone) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = contentColor.copy(alpha = 0.72f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Bu mesaj silindi",
                                    style = messageTextStyle,
                                    fontStyle = FontStyle.Italic,
                                    color = contentColor.copy(alpha = 0.78f)
                                )
                            }
                        } else {
                            when (message.messageType) {
                                MessageType.IMAGE.name -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(215.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(contentColor.copy(alpha = 0.08f))
                                            .clickable { onOpenImage(message.mediaUrl) }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(message.mediaUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = "Fotoğraf mesajı",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.GIF.name -> {
                                    val gifModel = remember(message.mediaUrl) {
                                        GifStudioUtils.toCoilGifModel(message.mediaUrl)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(215.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black.copy(alpha = 0.08f))
                                            .clickable { onOpenImage(message.mediaUrl) }
                                    ) {
                                        AsyncImage(
                                            model = gifModel,
                                            contentDescription = "GIF mesajı",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.62f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "GIF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.VIDEO.name -> {
                                    ChatVideoBubble(
                                        mediaUrl = message.mediaUrl,
                                        mediaName = message.mediaName,
                                        durationSec = message.mediaDurationSec,
                                        onClick = { onOpenVideo(message.mediaUrl, message.mediaName) }
                                    )
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.AUDIO.name -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        Surface(
                                            onClick = onPlayToggle,
                                            shape = CircleShape,
                                            color = contentColor.copy(alpha = 0.16f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isPlayingAudio) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = "Sesli mesajı oynat",
                                                    tint = contentColor
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        LinearProgressIndicator(
                                            progress = { if (isPlayingAudio) 0.65f else 0.0f },
                                            color = if (isMine) Color.White else PrimaryBlue,
                                            trackColor = contentColor.copy(alpha = 0.25f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = DateFormatUtils.formatDuration(message.mediaDurationSec),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = contentColor
                                        )
                                    }
                                }
                                MessageType.FILE.name -> {
                                    Surface(
                                        onClick = { onOpenMedia(message.mediaUrl) },
                                        color = contentColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Description, contentDescription = null, tint = contentColor)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = message.mediaName.ifBlank { "Dosya" },
                                                style = messageTextStyle,
                                                color = contentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                MessageType.POLL.name -> {
                                    PollMessageCard(
                                        message = message,
                                        currentUid = currentUid,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        onVoteOption = onVotePoll
                                    )
                                }
                                MessageType.LOCATION.name -> {
                                    LocationMessageCard(
                                        message = message,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        onOpenMap = onOpenMap,
                                        onStopLiveLocation = onStopLiveLocation
                                    )
                                }
                                MessageType.STATUS_SHARE.name, MessageType.STATUS_REPLY.name -> {
                                    StatusPreviewMessageCard(
                                        message = message,
                                        isMine = isMine,
                                        contentColor = contentColor
                                    )
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                            }

                            if (message.text.isNotBlank() &&
                                message.messageType != MessageType.POLL.name &&
                                message.messageType != MessageType.LOCATION.name
                            ) {
                                Text(
                                    text = message.text,
                                    style = messageTextStyle,
                                    color = contentColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            if (isStarred && !message.deletedForEveryone) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Yıldızlı",
                                    tint = if (isMine) Color(0xFFFDE047) else Color(0xFFF59E0B),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (message.edited) {
                                Text(
                                    text = "düzenlendi • ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.78f)
                                )
                            }
                            Text(
                                text = DateFormatUtils.formatMessageTime(message.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = 0.85f)
                            )
                            if (isMine) {
                                Spacer(modifier = Modifier.width(5.dp))
                                val isReadByOther = message.readByUids.any { it != message.senderId }
                                val isDeliveredToOther = isReadByOther || message.deliveredToUids.any { it != message.senderId }
                                Icon(
                                    imageVector = if (isDeliveredToOther) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                    contentDescription = when {
                                        isReadByOther -> "Okundu"
                                        isDeliveredToOther -> "İletildi"
                                        else -> "Gönderildi"
                                    },
                                    tint = if (isReadByOther) Turquoise else Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (message.reactions.isNotEmpty()) {
                val emojiGroups = remember(message.reactions) {
                    val map = linkedMapOf<String, MutableList<String>>()
                    message.reactions.forEach { (reactorUid, raw) ->
                        parseUserReactionEmojis(raw).forEach { emoji ->
                            map.getOrPut(emoji) { mutableListOf() }.add(reactorUid)
                        }
                    }
                    map
                }
                if (emojiGroups.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 5.dp, start = 4.dp, end = 4.dp)
                    ) {
                        emojiGroups.forEach { (emoji, reactorUids) ->
                            val reactedByMe = currentUid in reactorUids
                            Surface(
                                onClick = onReactionsClick,
                                shape = RoundedCornerShape(16.dp),
                                color = if (reactedByMe) {
                                    PrimaryBlue.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                border = BorderStroke(
                                    width = if (reactedByMe) 1.5.dp else 1.dp,
                                    color = if (reactedByMe) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant
                                ),
                                shadowElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = emoji, fontSize = 20.sp)
                                    if (reactorUids.size > 1) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = reactorUids.size.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (reactedByMe) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isMine) {
            Spacer(modifier = Modifier.width(8.dp))
            UserAvatar(
                photoUrl = senderPhotoUrl,
                displayName = senderDisplayName,
                size = 30.dp,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun AttachmentOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    gradientColors: List<Color>,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        GradientIconBadge(
            icon = icon,
            gradientColors = gradientColors,
            size = 56.dp,
            iconSize = 26.dp,
            cornerRadius = 18.dp,
            contentDescription = label
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private fun parseUserReactionEmojis(raw: String?): List<String> =
    raw.orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageReactionsSheet(
    message: ChatMessage,
    currentUid: String,
    myProfile: PublicProfile?,
    directoryProfiles: List<PublicProfile>,
    memberSummaries: Map<String, Map<String, Any?>>,
    onToggleReaction: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedFilter by rememberSaveable(message.id) { mutableStateOf("ALL") }

    val userReactions = remember(message.reactions) {
        message.reactions.entries
            .map { (uid, raw) -> uid to parseUserReactionEmojis(raw) }
            .filter { it.second.isNotEmpty() }
            .sortedByDescending { it.first == currentUid }
    }
    val emojiCounts = remember(userReactions) {
        val counts = linkedMapOf<String, Int>()
        userReactions.forEach { (_, emojis) ->
            emojis.forEach { emoji ->
                counts[emoji] = (counts[emoji] ?: 0) + 1
            }
        }
        counts
    }
    val filteredUsers = remember(userReactions, selectedFilter) {
        if (selectedFilter == "ALL") userReactions
        else userReactions.filter { (_, emojis) -> selectedFilter in emojis }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.reactionsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                }
            }

            if (emojiCounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = selectedFilter == "ALL"
                    Surface(
                        onClick = { selectedFilter = "ALL" },
                        shape = RoundedCornerShape(14.dp),
                        color = if (allSelected) PrimaryBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (allSelected) 1.5.dp else 1.dp,
                            color = if (allSelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = "${strings.all} (${emojiCounts.values.sum()})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (allSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }

                    emojiCounts.forEach { (emoji, count) ->
                        val selected = selectedFilter == emoji
                        Surface(
                            onClick = { selectedFilter = emoji },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PrimaryBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (filteredUsers.isEmpty()) {
                Text(
                    text = strings.whoReactedEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(filteredUsers, key = { _, item -> item.first }) { _, (reactorUid, emojis) ->
                        val isMe = reactorUid == currentUid
                        val profile = if (isMe) {
                            myProfile
                        } else {
                            directoryProfiles.firstOrNull { it.uid == reactorUid }
                        }
                        val summary = memberSummaries[reactorUid]
                        val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: (summary?.get("displayName") as? String)?.takeIf { it.isNotBlank() }
                            ?: "Kullanıcı"
                        val username = profile?.username?.takeIf { it.isNotBlank() }
                            ?: (summary?.get("username") as? String)?.takeIf { it.isNotBlank() }
                        val photoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() }
                            ?: (summary?.get("photoUrl") as? String)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenProfile(reactorUid) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                photoUrl = photoUrl,
                                displayName = displayName,
                                size = 42.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isMe) "$displayName (${strings.tabProfile})" else displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    VerifiedAccountBadge(username = username, iconSize = 15.dp)
                                }
                                if (!username.isNullOrBlank()) {
                                    Text(
                                        text = "@$username",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                emojis.forEach { emoji ->
                                    Surface(
                                        onClick = {
                                            if (isMe) onToggleReaction(emoji)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isMe) {
                                            PrimaryBlue.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 20.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun StatusPreviewMessageCard(
    message: ChatMessage,
    isMine: Boolean,
    contentColor: Color
) {
    val context = LocalContext.current
    val isReply = message.messageType == MessageType.STATUS_REPLY.name
    val bgColor = remember(message.sharedStatusBgHex) {
        try {
            Color(android.graphics.Color.parseColor(message.sharedStatusBgHex.ifBlank { "#2878F0" }))
        } catch (_: Exception) {
            PrimaryBlue
        }
    }
    val statusTextColor = remember(message.sharedStatusTextColorHex) {
        try {
            Color(android.graphics.Color.parseColor(message.sharedStatusTextColorHex.ifBlank { "#FFFFFF" }))
        } catch (_: Exception) {
            Color.White
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoStories,
                contentDescription = null,
                tint = if (isMine) Color.White.copy(alpha = 0.9f) else PrimaryBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = buildString {
                    append(if (isReply) "Duruma yanıt" else "Paylaşılan durum")
                    val authorLabel = message.sharedStatusAuthorName.ifBlank { message.sharedStatusAuthorUsername }
                    if (authorLabel.isNotBlank()) {
                        append(" • ")
                        append(authorLabel)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Static non-playing visual preview card (oynatmasız önizleme)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            if (message.sharedStatusType == StatusType.IMAGE.name && message.sharedStatusMediaUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(message.sharedStatusMediaUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Durum önizlemesi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.30f))
                )
            } else if (message.sharedStatusType == StatusType.VIDEO.name) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.38f))
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = message.sharedStatusText.ifBlank { "Video durum (önizleme)" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (message.sharedStatusType != StatusType.VIDEO.name && message.sharedStatusText.isNotBlank()) {
                Text(
                    text = message.sharedStatusText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (message.sharedStatusType == StatusType.IMAGE.name) Color.White else statusTextColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            if (message.sharedStatusPollQuestion.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Poll,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = message.sharedStatusPollQuestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (message.sharedStatusMusicTitle.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = message.sharedStatusMusicTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (message.sharedStatusText.isBlank() &&
                message.sharedStatusMediaUrl.isBlank() &&
                message.sharedStatusType != StatusType.VIDEO.name &&
                message.sharedStatusPollQuestion.isBlank()
            ) {
                Text(
                    text = "Durum Önizlemesi",
                    style = MaterialTheme.typography.labelMedium,
                    color = statusTextColor.copy(alpha = 0.9f)
                )
            }
        }
    }
}

