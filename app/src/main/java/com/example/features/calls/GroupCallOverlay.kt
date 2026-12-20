package com.example.features.calls

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.core.model.AudioRouteOption
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.Turquoise

@Composable
fun ActiveGroupCallMiniBanner(
    state: ActiveGroupCallState,
    onExpand: () -> Unit,
    onHangUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val call = state.call
    Surface(
        color = Color(0xFF047857),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
            .testTag("active_group_call_mini_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = call?.groupName?.ifBlank { "Grup Araması" } ?: "Grup Araması",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.phase == CallPhase.CONNECTED) {
                        "${call?.joinedUids?.size ?: 1} kişi • ${formatCallDuration(state.durationSec)}"
                    } else {
                        state.statusText
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onHangUp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("group_mini_banner_hangup_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ErrorRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "Grup aramasından ayrıl",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupCallOverlay(
    state: ActiveGroupCallState,
    currentUid: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onLeave: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeakerQuick: () -> Unit,
    onSelectRoute: (AudioRouteOption) -> Unit,
    onMinimize: () -> Unit
) {
    if (state.phase == CallPhase.IDLE || state.isMinimized) return
    val call = state.call
    var showAudioRouteSheet by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "group_call_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grp_pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grp_pulse_alpha"
    )

    val subtitleText = when (state.phase) {
        CallPhase.CONNECTED -> "${call?.joinedUids?.size ?: 1} kişi • ${formatCallDuration(state.durationSec)}"
        CallPhase.ENDED -> state.endReason ?: "Grup araması sona erdi"
        else -> state.statusText
    }

    Dialog(
        onDismissRequest = {
            if (state.phase != CallPhase.INCOMING_RINGING && state.phase != CallPhase.ENDED) {
                onMinimize()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                dialogWindow.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                WindowInsetsControllerCompat(dialogWindow, dialogView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }

        BackHandler {
            when (state.phase) {
                CallPhase.INCOMING_RINGING -> onDecline()
                CallPhase.ENDED -> {}
                else -> onMinimize()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF071A1F), Color(0xFF0E2B36), Color(0xFF0A3D3A))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (state.phase != CallPhase.INCOMING_RINGING && state.phase != CallPhase.ENDED) {
                        IconButton(
                            onClick = onMinimize,
                            modifier = Modifier.testTag("group_call_minimize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Küçült",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = Turquoise,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Grup Sesli Araması",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(110.dp)) {
                    if (state.phase != CallPhase.ENDED) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(pulseScale)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(Turquoise)
                        )
                    }
                    UserAvatar(
                        photoUrl = call?.groupPhotoUrl?.takeIf { it.isNotBlank() },
                        displayName = call?.groupName?.ifBlank { "Grup" } ?: "Grup",
                        size = 86.dp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = call?.groupName?.ifBlank { "Grup Sohbeti" } ?: "Grup Sohbeti",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Participants Grid
                val participants = call?.participantUids.orEmpty()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        participants.forEach { memberUid ->
                            val summary = call?.memberSummaries?.get(memberUid)
                            val name = ((summary?.get("displayName") as? String)?.ifBlank { null }
                                ?: if (memberUid == currentUid) "Sen" else "Üye")
                            val photo = (summary?.get("photoUrl") as? String)?.takeIf { it.isNotBlank() }
                            val isJoined = memberUid in (call?.joinedUids.orEmpty())
                            val isDeclined = memberUid in (call?.declinedUids.orEmpty())
                            val statusLabel = when {
                                memberUid == currentUid && isJoined -> "Bağlı (Sen)"
                                isJoined -> "Konuşmada"
                                isDeclined -> "Reddetti"
                                else -> "Çalıyor..."
                            }
                            val statusColor = when {
                                isJoined -> Color(0xFF34D399)
                                isDeclined -> ErrorRed
                                else -> Color.White.copy(alpha = 0.72f)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = if (isJoined) 0.14f else 0.07f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isJoined) Color(0xFF34D399).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.width(102.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    UserAvatar(
                                        photoUrl = photo,
                                        displayName = name,
                                        size = 48.dp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (state.phase == CallPhase.INCOMING_RINGING) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                onClick = onDecline,
                                shape = CircleShape,
                                color = ErrorRed,
                                modifier = Modifier
                                    .size(68.dp)
                                    .testTag("group_call_decline_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = "Reddet",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Reddet", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                onClick = onAccept,
                                shape = CircleShape,
                                color = Color(0xFF10B981),
                                modifier = Modifier
                                    .size(68.dp)
                                    .testTag("group_call_accept_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Katıl",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Katıl", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                onClick = onToggleMute,
                                shape = CircleShape,
                                color = if (state.isMuted) Color.White else Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .size(58.dp)
                                    .testTag("group_call_mute_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = if (state.isMuted) "Sesi aç" else "Sessize al",
                                        tint = if (state.isMuted) Color(0xFF0B1324) else Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (state.isMuted) "Sessizde" else "Mikrofon",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                onClick = onLeave,
                                shape = CircleShape,
                                color = ErrorRed,
                                modifier = Modifier
                                    .size(68.dp)
                                    .testTag("group_call_leave_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = "Ayrıl",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Ayrıl", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val speakerOn = state.currentRoute == AudioRouteOption.SPEAKER
                            Surface(
                                onClick = {
                                    if (state.availableRoutes.size > 2) showAudioRouteSheet = true
                                    else onToggleSpeakerQuick()
                                },
                                shape = CircleShape,
                                color = if (speakerOn) Turquoise else Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .size(58.dp)
                                    .testTag("group_call_speaker_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    val routeIcon = when (state.currentRoute) {
                                        AudioRouteOption.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
                                        AudioRouteOption.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                                        AudioRouteOption.WIRED_HEADSET -> Icons.Rounded.Headset
                                        AudioRouteOption.EARPIECE -> Icons.Rounded.Hearing
                                    }
                                    Icon(
                                        imageVector = routeIcon,
                                        contentDescription = state.currentRoute.label,
                                        tint = if (speakerOn) Color(0xFF071A1F) else Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = state.currentRoute.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAudioRouteSheet) {
        ModalBottomSheet(onDismissRequest = { showAudioRouteSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Ses Çıkışı",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                state.availableRoutes.forEach { route ->
                    val selected = route == state.currentRoute
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectRoute(route)
                                showAudioRouteSheet = false
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (route) {
                                AudioRouteOption.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
                                AudioRouteOption.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                                AudioRouteOption.WIRED_HEADSET -> Icons.Rounded.Headset
                                AudioRouteOption.EARPIECE -> Icons.Rounded.PhoneInTalk
                            },
                            contentDescription = null,
                            tint = if (selected) Turquoise else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = route.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Turquoise)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
