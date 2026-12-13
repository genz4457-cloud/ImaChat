package com.example.features.status

import android.media.MediaMetadataRetriever
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.MusicDisplayStyle
import com.example.core.model.StatusMusicTrack
import com.example.core.model.StatusOverlayItem
import com.example.core.model.StatusPrivacy
import com.example.core.model.StatusType
import com.example.core.model.TextAlignOption
import com.example.core.model.TextPositionOption
import com.example.core.model.safeEnum
import com.example.core.util.MediaUtils
import com.example.features.chat.SearchableEmojiPickerContent
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerticalStatusComposerScreen(
    defaultPrivacy: StatusPrivacy,
    isPublishing: Boolean = false,
    onBack: () -> Unit,
    onPublishText: (
        text: String,
        fontSize: Int,
        textColorHex: String,
        bgHex: String,
        align: TextAlignOption,
        pos: TextPositionOption,
        privacy: StatusPrivacy,
        textScale: Float,
        textOffsetX: Float,
        textOffsetY: Float,
        durationSec: Int,
        music: StatusMusicTrack?,
        overlays: List<StatusOverlayItem>,
        pollQuestion: String,
        pollOptions: List<String>,
        pollOffsetX: Float,
        pollOffsetY: Float,
        pollScale: Float,
        allowShare: Boolean
    ) -> Unit,
    onPublishMedia: (
        type: StatusType,
        caption: String,
        mediaUrl: String,
        privacy: StatusPrivacy,
        textColorHex: String,
        bgHex: String,
        fontSize: Int,
        mediaScale: Float,
        mediaOffsetX: Float,
        mediaOffsetY: Float,
        textScale: Float,
        textOffsetX: Float,
        textOffsetY: Float,
        durationSec: Int,
        music: StatusMusicTrack?,
        overlays: List<StatusOverlayItem>,
        pollQuestion: String,
        pollOptions: List<String>,
        pollOffsetX: Float,
        pollOffsetY: Float,
        pollScale: Float,
        allowShare: Boolean
    ) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf(StatusType.TEXT) }
    var bgColorHex by remember { mutableStateOf("#2878F0") }
    var durationSec by remember { mutableFloatStateOf(10f) }
    var privacy by remember { mutableStateOf(defaultPrivacy) }
    var allowShare by remember { mutableStateOf(true) }
    var selectedMediaUrl by remember { mutableStateOf<String?>(null) }

    // Music
    var selectedMusic by remember { mutableStateOf<StatusMusicTrack?>(null) }
    var showMusicPickerSheet by remember { mutableStateOf(false) }
    var isComposerMusicPlaying by remember { mutableStateOf(false) }
    var composerMusicError by remember { mutableStateOf<String?>(null) }

    // Multiple Text & Emoji Overlays
    val overlays = remember { mutableStateListOf<StatusOverlayItem>() }
    var selectedOverlayId by remember { mutableStateOf<String?>(null) }
    var editingTextItem by remember { mutableStateOf<StatusOverlayItem?>(null) }
    var showTextEditorSheet by remember { mutableStateOf(false) }
    var showEmojiPickerSheet by remember { mutableStateOf(false) }

    // Poll State
    var pollQuestion by remember { mutableStateOf("") }
    var pollOptions by remember { mutableStateOf(listOf("", "")) }
    var pollOffsetX by remember { mutableFloatStateOf(0f) }
    var pollOffsetY by remember { mutableFloatStateOf(0.14f) }
    var pollScale by remember { mutableFloatStateOf(1f) }
    var isPollSelected by remember { mutableStateOf(false) }
    var showPollEditorSheet by remember { mutableStateOf(false) }

    // Unified Settings Sheet
    var showStudioSettingsSheet by remember { mutableStateOf(false) }

    // Media transforms
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var mediaScale by remember { mutableFloatStateOf(1f) }
    var mediaOffsetX by remember { mutableFloatStateOf(0f) }
    var mediaOffsetY by remember { mutableFloatStateOf(0f) }

    val maxDurationSec = if (selectedType == StatusType.VIDEO) 60 else 30
    val hasPoll = pollQuestion.isNotBlank() && pollOptions.count { it.isNotBlank() } >= 2
    val hasCanvasAdjustments = overlays.isNotEmpty() || hasPoll ||
        mediaScale != 1f || mediaOffsetX != 0f || mediaOffsetY != 0f

    val resetAllTransforms: () -> Unit = {
        mediaScale = 1f
        mediaOffsetX = 0f
        mediaOffsetY = 0f
        pollOffsetX = 0f
        pollOffsetY = if (overlays.isEmpty()) 0f else 0.14f
        pollScale = 1f
        val resetItems = overlays.mapIndexed { idx, item ->
            val staggerY = ((idx % 4) - 1.5) * 0.08
            item.copy(x = 0.0, y = staggerY, scale = 1.0)
        }
        overlays.clear()
        overlays.addAll(resetItems)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri, maxDimension = 960)
                }
                if (compressed != null) {
                    selectedType = StatusType.IMAGE
                    selectedMediaUrl = compressed
                    durationSec = durationSec.coerceIn(3f, 30f)
                    mediaScale = 1f
                    mediaOffsetX = 0f
                    mediaOffsetY = 0f
                } else {
                    Toast.makeText(context, "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    MediaUtils.copyMediaToAppCache(context, uri, "status_video")?.first
                }
                if (copied != null) {
                    selectedType = StatusType.VIDEO
                    selectedMediaUrl = copied
                } else {
                    Toast.makeText(context, "Video yüklenemedi.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val detectedSec = withContext(Dispatchers.IO) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                        if (durationMs > 0L) ((durationMs + 500L) / 1000L).toInt() else null
                    } catch (_: Throwable) {
                        null
                    } finally {
                        try {
                            retriever.release()
                        } catch (_: Throwable) {
                        }
                    }
                }
                if (detectedSec != null) {
                    durationSec = detectedSec.coerceIn(3, 60).toFloat()
                }
            }
        }
    }

    val bgColor = parseColorSafe(bgColorHex, PrimaryBlue)
    val canPublish = if (selectedType == StatusType.TEXT) {
        overlays.isNotEmpty() || hasPoll || selectedMusic != null
    } else {
        !selectedMediaUrl.isNullOrBlank()
    }

    val textCount = overlays.count { it.kind == "TEXT" }
    val emojiCount = overlays.count { it.kind == "EMOJI" }

    Surface(
        color = Color(0xFF0A0F1A),
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Hidden audio-only preview engine outside scrolling areas
            if (selectedMusic != null && !showMusicPickerSheet) {
                HiddenYouTubeAudioEngine(
                    videoId = selectedMusic?.videoId,
                    directAudioUrl = selectedMusic?.audioUrl.orEmpty(),
                    trackTitle = selectedMusic?.title.orEmpty(),
                    trackArtist = selectedMusic?.artist.orEmpty(),
                    startSec = selectedMusic?.startSec ?: 0,
                    isPlaying = isComposerMusicPlaying,
                    isMuted = false,
                    onPlaybackError = { composerMusicError = it }
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Clean Top Header Bar with Live Settings Summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("status_composer_back")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.09f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Clickable Studio Summary Pill (opens Settings)
                    Surface(
                        onClick = { showStudioSettingsSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Yeni Durum",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val privacyIcon = when (privacy) {
                                        StatusPrivacy.PUBLIC -> Icons.Rounded.Public
                                        StatusPrivacy.FOLLOWERS -> Icons.Rounded.Group
                                        StatusPrivacy.CLOSE_FRIENDS -> Icons.Rounded.Favorite
                                    }
                                    Icon(
                                        imageVector = privacyIcon,
                                        contentDescription = null,
                                        tint = Turquoise,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${privacy.label} • ${durationSec.toInt()} sn • ${if (allowShare) "Paylaşım açık" else "Paylaşım kapalı"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Ayarları aç",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            isComposerMusicPlaying = false
                            val clampedDuration = durationSec.toInt().coerceIn(3, maxDurationSec)
                            val primaryText = overlays.firstOrNull { it.kind == "TEXT" && it.text.isNotBlank() }
                            val fallbackSummary = primaryText?.text
                                ?: overlays.joinToString(" ") { it.text }.trim().take(200)
                                    .ifBlank {
                                        when {
                                            hasPoll -> "📊 $pollQuestion"
                                            selectedMusic != null -> "🎵 ${selectedMusic?.title.orEmpty()}"
                                            else -> ""
                                        }
                                    }
                            val snapshotOverlays = overlays.toList()
                            val cleanPollOpts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)

                            if (selectedType == StatusType.TEXT) {
                                onPublishText(
                                    fallbackSummary,
                                    primaryText?.fontSizeSp?.toInt() ?: 24,
                                    primaryText?.textColorHex ?: "#FFFFFF",
                                    bgColorHex,
                                    safeEnum(primaryText?.textAlign, TextAlignOption.CENTER),
                                    TextPositionOption.CENTER,
                                    privacy,
                                    primaryText?.scale?.toFloat() ?: 1f,
                                    primaryText?.x?.toFloat() ?: 0f,
                                    primaryText?.y?.toFloat() ?: 0f,
                                    clampedDuration,
                                    selectedMusic,
                                    snapshotOverlays,
                                    if (hasPoll) pollQuestion else "",
                                    if (hasPoll) cleanPollOpts else emptyList(),
                                    pollOffsetX,
                                    pollOffsetY,
                                    pollScale,
                                    allowShare
                                )
                            } else if (!selectedMediaUrl.isNullOrBlank()) {
                                onPublishMedia(
                                    selectedType,
                                    fallbackSummary,
                                    selectedMediaUrl!!,
                                    privacy,
                                    primaryText?.textColorHex ?: "#FFFFFF",
                                    bgColorHex,
                                    primaryText?.fontSizeSp?.toInt() ?: 24,
                                    mediaScale,
                                    mediaOffsetX,
                                    mediaOffsetY,
                                    primaryText?.scale?.toFloat() ?: 1f,
                                    primaryText?.x?.toFloat() ?: 0f,
                                    primaryText?.y?.toFloat() ?: 0f,
                                    clampedDuration,
                                    selectedMusic,
                                    snapshotOverlays,
                                    if (hasPoll) pollQuestion else "",
                                    if (hasPoll) cleanPollOpts else emptyList(),
                                    pollOffsetX,
                                    pollOffsetY,
                                    pollScale,
                                    allowShare
                                )
                            }
                        },
                        enabled = canPublish && !isPublishing,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            disabledContainerColor = Color.White.copy(alpha = 0.14f),
                            disabledContentColor = Color.White.copy(alpha = 0.42f)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("status_publish_button")
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(strings.publish, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2. Vertical 9:16 WYSIWYG Story Canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
                            .widthIn(max = maxWidth)
                            .clip(RoundedCornerShape(26.dp))
                            .background(bgColor)
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(26.dp))
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        selectedOverlayId = null
                                        isPollSelected = false
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Media / Empty State Layer
                        if (selectedType == StatusType.IMAGE && selectedMediaUrl != null) {
                            AsyncImage(
                                model = selectedMediaUrl,
                                contentDescription = "Durum fotoğrafı",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(selectedMediaUrl) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            mediaScale = (mediaScale * zoom).coerceIn(0.45f, 3.0f)
                                            val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                            val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                            mediaOffsetX = (mediaOffsetX + pan.x / w).coerceIn(-0.48f, 0.48f)
                                            mediaOffsetY = (mediaOffsetY + pan.y / h).coerceIn(-0.48f, 0.48f)
                                        }
                                    }
                                    .graphicsLayer(
                                        scaleX = mediaScale,
                                        scaleY = mediaScale,
                                        translationX = mediaOffsetX * canvasSize.width,
                                        translationY = mediaOffsetY * canvasSize.height
                                    )
                            )
                        } else if (selectedType == StatusType.VIDEO && selectedMediaUrl != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircleOutline,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(64.dp)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = "Video hazır • ${durationSec.toInt()} sn",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        } else if (selectedType != StatusType.TEXT) {
                            Surface(
                                onClick = {
                                    if (selectedType == StatusType.IMAGE) {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    } else {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    }
                                },
                                color = Color.Black.copy(alpha = 0.38f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedType == StatusType.IMAGE) "Galeriden Fotoğraf Seç" else "Galeriden Video Seç",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else if (overlays.isEmpty() && !hasPoll) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .padding(24.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        editingTextItem = null
                                        showTextEditorSheet = true
                                    }
                                    .padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Durumunu tasarla",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Yazmak için dokun veya alttan emoji, anket ve müzik ekle",
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Multiple Text & Emoji Overlays
                        overlays.forEach { item ->
                            val isSelected = selectedOverlayId == item.id
                            val isEmoji = item.kind == "EMOJI"
                            val itemTextColor = parseColorSafe(item.textColorHex, Color.White)
                            val itemBgColor = if (item.bgColorHex == "TRANSPARENT" || item.bgColorHex.isBlank()) {
                                Color.Transparent
                            } else {
                                parseColorSafe(item.bgColorHex, Color.Black).copy(alpha = 0.72f)
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .graphicsLayer(
                                        scaleX = item.scale.toFloat().coerceIn(0.4f, 4.0f),
                                        scaleY = item.scale.toFloat().coerceIn(0.4f, 4.0f),
                                        translationX = item.x.toFloat() * canvasSize.width,
                                        translationY = item.y.toFloat() * canvasSize.height
                                    )
                                    .pointerInput(item.id) {
                                        detectTapGestures(
                                            onTap = {
                                                selectedOverlayId = item.id
                                                isPollSelected = false
                                            }
                                        )
                                    }
                                    .pointerInput(item.id, canvasSize) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val index = overlays.indexOfFirst { it.id == item.id }
                                            if (index >= 0) {
                                                val current = overlays[index]
                                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                                val nextScale = (current.scale * zoom).coerceIn(0.45, 3.6)
                                                val nextX = (current.x + pan.x / w).coerceIn(-0.46, 0.46)
                                                val nextY = (current.y + pan.y / h).coerceIn(-0.46, 0.46)
                                                overlays[index] = current.copy(scale = nextScale, x = nextX, y = nextY)
                                                selectedOverlayId = item.id
                                                isPollSelected = false
                                            }
                                        }
                                    }
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = Color.White,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isEmoji) Color.Transparent else itemBgColor)
                                    .padding(horizontal = if (isEmoji) 6.dp else 12.dp, vertical = if (isEmoji) 4.dp else 7.dp)
                            ) {
                                if (isEmoji) {
                                    Text(
                                        text = item.text,
                                        fontSize = item.fontSizeSp.toInt().coerceIn(28, 56).sp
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

                        // Draggable / Scalable Poll Sticker
                        if (hasPoll) {
                            val cleanOpts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 20.dp)
                                    .graphicsLayer(
                                        scaleX = pollScale.coerceIn(0.55f, 1.8f),
                                        scaleY = pollScale.coerceIn(0.55f, 1.8f),
                                        translationX = pollOffsetX * canvasSize.width,
                                        translationY = pollOffsetY * canvasSize.height
                                    )
                                    .pointerInput(hasPoll) {
                                        detectTapGestures(
                                            onTap = {
                                                isPollSelected = true
                                                selectedOverlayId = null
                                            }
                                        )
                                    }
                                    .pointerInput(hasPoll, canvasSize) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            pollScale = (pollScale * zoom).coerceIn(0.6f, 1.5f)
                                            val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                            val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                            pollOffsetX = (pollOffsetX + pan.x / w).coerceIn(-0.42f, 0.42f)
                                            pollOffsetY = (pollOffsetY + pan.y / h).coerceIn(-0.42f, 0.42f)
                                            isPollSelected = true
                                            selectedOverlayId = null
                                        }
                                    }
                                    .then(
                                        if (isPollSelected) {
                                            Modifier.border(1.5.dp, Color.White, RoundedCornerShape(20.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                StatusPollCard(
                                    question = pollQuestion.trim(),
                                    options = cleanOpts,
                                    votes = emptyMap(),
                                    currentUid = "",
                                    interactive = false,
                                    onVote = {}
                                )
                            }
                        }

                        // Top-Right Quick Canvas Actions (Media Swap & Reset)
                        if (hasCanvasAdjustments || (selectedType != StatusType.TEXT && selectedMediaUrl != null)) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selectedType != StatusType.TEXT && selectedMediaUrl != null) {
                                    Surface(
                                        onClick = {
                                            if (selectedType == StatusType.IMAGE) {
                                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            } else {
                                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                            }
                                        },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = "Medyayı değiştir",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (hasCanvasAdjustments) {
                                    Surface(
                                        onClick = { resetAllTransforms() },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.RestartAlt,
                                                contentDescription = "Konumu sıfırla",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Music Preview Sticker & Compact Audio Control at Top-Center
                        selectedMusic?.let { music ->
                            val composerStyle = safeEnum(music.displayStyle, MusicDisplayStyle.GLASS_PILL)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp, start = 14.dp, end = 52.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (composerStyle != MusicDisplayStyle.HIDDEN) {
                                    StatusMusicStickerOverlay(
                                        title = music.title,
                                        artist = music.artist,
                                        artworkUrl = music.artworkUrl,
                                        isPlaying = isComposerMusicPlaying && !showMusicPickerSheet,
                                        isMuted = false,
                                        showMuteToggle = false,
                                        displayStyle = composerStyle,
                                        onClick = {
                                            isComposerMusicPlaying = false
                                            showMusicPickerSheet = true
                                        }
                                    )
                                }

                                // Compact inline music control pill (never shifts outer layout)
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                composerMusicError = null
                                                isComposerMusicPlaying = !isComposerMusicPlaying
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isComposerMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isComposerMusicPlaying) "Duraklat" else "Oynat",
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Text(
                                            text = if (composerStyle == MusicDisplayStyle.HIDDEN) {
                                                "${music.title} (Gizli)"
                                            } else if (!composerMusicError.isNullOrBlank()) {
                                                "Ses hatası"
                                            } else {
                                                if (isComposerMusicPlaying) "Çalıyor" else "Önizle"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 140.dp)
                                        )
                                        Text(
                                            text = "• Değiştir",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Turquoise,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    isComposerMusicPlaying = false
                                                    showMusicPickerSheet = true
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Contextual Selection Floating Pill (Scale - / +, Edit, Delete)
                        val activeOverlay = overlays.firstOrNull { it.id == selectedOverlayId }
                        if (activeOverlay != null || isPollSelected) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (activeOverlay != null) {
                                                val idx = overlays.indexOfFirst { it.id == activeOverlay.id }
                                                if (idx >= 0) {
                                                    overlays[idx] = activeOverlay.copy(
                                                        scale = (activeOverlay.scale - 0.15).coerceIn(0.45, 3.6)
                                                    )
                                                }
                                            } else if (isPollSelected) {
                                                pollScale = (pollScale - 0.1f).coerceIn(0.6f, 1.5f)
                                            }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Küçült", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (activeOverlay != null) {
                                                val idx = overlays.indexOfFirst { it.id == activeOverlay.id }
                                                if (idx >= 0) {
                                                    overlays[idx] = activeOverlay.copy(
                                                        scale = (activeOverlay.scale + 0.15).coerceIn(0.45, 3.6)
                                                    )
                                                }
                                            } else if (isPollSelected) {
                                                pollScale = (pollScale + 0.1f).coerceIn(0.6f, 1.5f)
                                            }
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Büyüt", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }

                                    if (activeOverlay?.kind == "TEXT") {
                                        TextButton(
                                            onClick = {
                                                editingTextItem = activeOverlay
                                                showTextEditorSheet = true
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Düzenle", color = Color.White)
                                        }
                                    } else if (isPollSelected) {
                                        TextButton(onClick = { showPollEditorSheet = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Düzenle", color = Color.White)
                                        }
                                    }

                                    TextButton(
                                        onClick = {
                                            if (activeOverlay != null) {
                                                overlays.removeAll { it.id == activeOverlay.id }
                                                selectedOverlayId = null
                                            } else if (isPollSelected) {
                                                pollQuestion = ""
                                                pollOptions = listOf("", "")
                                                isPollSelected = false
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Sil", color = Color(0xFFFF6B6B))
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Organized Bottom Studio Dock
                Surface(
                    color = Color(0xFF121A2B),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    tonalElevation = 6.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(top = 10.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Tier A: Evenly-distributed 3-segment Content Mode Switcher
                        Surface(
                            color = Color.White.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StudioSegmentTab(
                                    label = strings.textTab,
                                    icon = Icons.Rounded.TextFields,
                                    selected = selectedType == StatusType.TEXT,
                                    onClick = {
                                        selectedType = StatusType.TEXT
                                        selectedMediaUrl = null
                                        durationSec = durationSec.coerceIn(3f, 30f)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioSegmentTab(
                                    label = strings.photo,
                                    icon = Icons.Rounded.Image,
                                    selected = selectedType == StatusType.IMAGE,
                                    onClick = {
                                        selectedType = StatusType.IMAGE
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StudioSegmentTab(
                                    label = strings.video,
                                    icon = Icons.Rounded.Videocam,
                                    selected = selectedType == StatusType.VIDEO,
                                    onClick = {
                                        selectedType = StatusType.VIDEO
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Tier B: Quick Background Color Strip (for Text & Image frames)
                        AnimatedVisibility(visible = selectedType != StatusType.VIDEO) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "Arka plan rengi",
                                    tint = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(18.dp)
                                )
                                STATUS_BG_COLORS.forEach { hex ->
                                    StudioColorCircle(
                                        color = parseColorSafe(hex, PrimaryBlue),
                                        selected = bgColorHex == hex,
                                        onClick = { bgColorHex = hex },
                                        sizeDp = 26
                                    )
                                }
                            }
                        }

                        // Tier C: 5 Fixed, Evenly-Spaced Studio Tool Tiles (No horizontal scroll)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioToolTile(
                                label = "Metin",
                                icon = Icons.Rounded.TextFields,
                                accentColor = Turquoise,
                                badgeText = if (textCount > 0) textCount.toString() else null,
                                isActive = textCount > 0,
                                onClick = {
                                    editingTextItem = null
                                    showTextEditorSheet = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("status_add_text_button")
                            )
                            StudioToolTile(
                                label = "Emoji",
                                icon = Icons.Rounded.EmojiEmotions,
                                accentColor = Color(0xFFFBBF24),
                                badgeText = if (emojiCount > 0) emojiCount.toString() else null,
                                isActive = emojiCount > 0,
                                onClick = { showEmojiPickerSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("status_add_emoji_button")
                            )
                            StudioToolTile(
                                label = "Anket",
                                icon = Icons.Rounded.Poll,
                                accentColor = PrimaryBlue,
                                isActive = hasPoll,
                                onClick = { showPollEditorSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("status_add_poll_button")
                            )
                            StudioToolTile(
                                label = "Müzik",
                                icon = Icons.Rounded.MusicNote,
                                accentColor = PurpleAccent,
                                isActive = selectedMusic != null,
                                onClick = {
                                    isComposerMusicPlaying = false
                                    showMusicPickerSheet = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_status_music_button")
                            )
                            StudioToolTile(
                                label = "Ayarlar",
                                icon = Icons.Rounded.Tune,
                                accentColor = Color(0xFF60A5FA),
                                isActive = !allowShare || privacy != defaultPrivacy,
                                onClick = { showStudioSettingsSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("status_bg_settings_button")
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Text Overlay Sheet
    if (showTextEditorSheet) {
        StatusTextOverlayEditorSheet(
            initialItem = editingTextItem,
            previewBgColorHex = bgColorHex,
            onSave = { saved ->
                val idx = overlays.indexOfFirst { it.id == saved.id }
                if (idx >= 0) {
                    overlays[idx] = saved
                } else {
                    val staggerY = ((overlays.size % 5) - 2) * 0.08
                    overlays.add(saved.copy(y = staggerY))
                }
                selectedOverlayId = saved.id
                isPollSelected = false
                showTextEditorSheet = false
            },
            onDismiss = { showTextEditorSheet = false }
        )
    }

    // Searchable Emoji Sticker Picker Sheet
    if (showEmojiPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEmojiPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Duruma Emoji Ekle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showEmojiPickerSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }
                SearchableEmojiPickerContent(
                    onEmojiSelected = { emoji ->
                        val staggerX = (((overlays.size % 3) - 1) * 0.12)
                        val staggerY = (((overlays.size % 4) - 1.5) * 0.10)
                        val newItem = StatusOverlayItem(
                            id = "em_${System.currentTimeMillis()}_${overlays.size}",
                            kind = "EMOJI",
                            text = emoji,
                            fontSizeSp = 40L,
                            x = staggerX,
                            y = staggerY,
                            scale = 1.0
                        )
                        overlays.add(newItem)
                        selectedOverlayId = newItem.id
                        isPollSelected = false
                        showEmojiPickerSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    // Poll Creator / Editor Sheet
    if (showPollEditorSheet) {
        StatusPollEditorSheet(
            initialQuestion = pollQuestion,
            initialOptions = pollOptions,
            onSave = { q, opts ->
                pollQuestion = q
                pollOptions = opts
                isPollSelected = true
                selectedOverlayId = null
                showPollEditorSheet = false
            },
            onRemove = {
                pollQuestion = ""
                pollOptions = listOf("", "")
                isPollSelected = false
                showPollEditorSheet = false
            },
            onDismiss = { showPollEditorSheet = false }
        )
    }

    // Unified Status Settings Sheet
    if (showStudioSettingsSheet) {
        StatusStudioSettingsSheet(
            bgColorHex = bgColorHex,
            onSelectBgColor = { bgColorHex = it },
            durationSec = durationSec,
            maxDurationSec = maxDurationSec,
            selectedType = selectedType,
            onDurationChange = { durationSec = it },
            privacy = privacy,
            onPrivacyChange = { privacy = it },
            allowShare = allowShare,
            onAllowShareChange = { allowShare = it },
            hasCanvasAdjustments = hasCanvasAdjustments,
            onResetCanvas = resetAllTransforms,
            onDismiss = { showStudioSettingsSheet = false }
        )
    }

    if (showMusicPickerSheet) {
        YouTubeMusicPickerSheet(
            initialMusic = selectedMusic,
            statusDurationSec = durationSec.toInt().coerceIn(3, maxDurationSec),
            onSelectMusic = { track ->
                composerMusicError = null
                selectedMusic = track
                isComposerMusicPlaying = true
            },
            onRemoveMusic = {
                composerMusicError = null
                isComposerMusicPlaying = false
                selectedMusic = null
            },
            onDismiss = { showMusicPickerSheet = false }
        )
    }
}

@Composable
private fun StudioSegmentTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = if (selected) PrimaryBlue else Color.Transparent,
        modifier = modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun StudioToolTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean = false,
    badgeText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f)
        ),
        modifier = modifier.height(58.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 5.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0F1A)
                    )
                }
            }
        }
    }
}
