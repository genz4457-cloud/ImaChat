package com.example.features.status

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.StatusOverlayItem
import com.example.core.model.StatusPrivacy
import com.example.core.model.StatusType
import com.example.core.model.TextAlignOption
import com.example.core.model.safeEnum
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

internal val STATUS_BG_COLORS = listOf(
    "#2878F0", "#1D4ED8", "#20C9C3", "#0D9488",
    "#8664E8", "#6D28D9", "#EC4899", "#E11D48",
    "#E53935", "#F97316", "#D97706", "#10B981",
    "#059669", "#0EA5E9", "#142D4E", "#1F2937",
    "#111827", "#4C1D95"
)

internal val STATUS_TEXT_COLORS = listOf(
    "#FFFFFF", "#142D4E", "#FDE047", "#20C9C3",
    "#F472B6", "#93C5FD", "#FCA5A5", "#111827"
)

internal val OVERLAY_PILL_BG_OPTIONS = listOf(
    "TRANSPARENT", "#000000", "#FFFFFF", "#2878F0", "#8664E8", "#EC4899", "#10B981"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun StatusTextOverlayEditorSheet(
    initialItem: StatusOverlayItem?,
    previewBgColorHex: String,
    onSave: (StatusOverlayItem) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialItem?.text.orEmpty()) }
    var fontSize by remember { mutableFloatStateOf((initialItem?.fontSizeSp ?: 24L).toFloat()) }
    var textColorHex by remember { mutableStateOf(initialItem?.textColorHex ?: "#FFFFFF") }
    var bgColorHex by remember { mutableStateOf(initialItem?.bgColorHex ?: "TRANSPARENT") }
    var alignOption by remember {
        mutableStateOf(safeEnum(initialItem?.textAlign, TextAlignOption.CENTER))
    }

    val previewCanvasColor = parseColorSafe(previewBgColorHex, PrimaryBlue)
    val previewTextColor = parseColorSafe(textColorHex, Color.White)
    val previewPillColor = if (bgColorHex == "TRANSPARENT") {
        Color.Transparent
    } else {
        parseColorSafe(bgColorHex, Color.Black).copy(alpha = 0.72f)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialItem == null) "Metin Ekle" else "Metni Düzenle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // Live WYSIWYG Preview Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = previewCanvasColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewPillColor)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = text.ifBlank { "Önizleme metni" },
                            color = if (text.isBlank()) previewTextColor.copy(alpha = 0.55f) else previewTextColor,
                            fontSize = fontSize.toInt().coerceIn(14, 34).sp,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                shadow = Shadow(color = Color.Black.copy(alpha = 0.4f), blurRadius = 5f)
                            ),
                            textAlign = when (alignOption) {
                                TextAlignOption.START -> TextAlign.Start
                                TextAlignOption.CENTER -> TextAlign.Center
                                TextAlignOption.END -> TextAlign.End
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(400) },
                label = { Text("Metninizi yazın") },
                maxLines = 4,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Default),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_overlay_text_input")
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Boyut", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${fontSize.toInt()} sp",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 14f..42f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hizalama", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { alignOption = TextAlignOption.START }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.FormatAlignLeft,
                                    contentDescription = "Sola yasla",
                                    tint = if (alignOption == TextAlignOption.START) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { alignOption = TextAlignOption.CENTER }) {
                                Icon(
                                    Icons.Rounded.FormatAlignCenter,
                                    contentDescription = "Ortala",
                                    tint = if (alignOption == TextAlignOption.CENTER) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { alignOption = TextAlignOption.END }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.FormatAlignRight,
                                    contentDescription = "Sağa yasla",
                                    tint = if (alignOption == TextAlignOption.END) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text("Yazı Rengi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        STATUS_TEXT_COLORS.forEach { hex ->
                            StudioColorCircle(
                                color = parseColorSafe(hex, Color.White),
                                selected = textColorHex == hex,
                                onClick = { textColorHex = hex }
                            )
                        }
                    }

                    Text("Kutu Arka Planı", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OVERLAY_PILL_BG_OPTIONS.forEach { hex ->
                            val isClear = hex == "TRANSPARENT"
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isClear) MaterialTheme.colorScheme.surface else parseColorSafe(hex, Color.Black))
                                    .border(
                                        width = if (bgColorHex == hex) 2.5.dp else 1.dp,
                                        color = if (bgColorHex == hex) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable { bgColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isClear) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Şeffaf", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val saved = (initialItem ?: StatusOverlayItem(
                        id = "txt_${System.currentTimeMillis()}_${(100..999).random()}",
                        kind = "TEXT"
                    )).copy(
                        text = text.trim(),
                        fontSizeSp = fontSize.toLong(),
                        textColorHex = textColorHex,
                        bgColorHex = bgColorHex,
                        textAlign = alignOption.name
                    )
                    onSave(saved)
                },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("status_overlay_text_save")
            ) {
                Text(if (initialItem == null) "Duruma Ekle" else "Güncelle", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusPollEditorSheet(
    initialQuestion: String,
    initialOptions: List<String>,
    onSave: (question: String, options: List<String>) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf(initialQuestion) }
    val options = remember {
        mutableStateListOf<String>().apply {
            val base = initialOptions.take(4)
            addAll(base)
            while (size < 2) add("")
        }
    }

    val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
    val canSave = question.isNotBlank() && cleanOptions.size >= 2

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Poll, contentDescription = null, tint = PrimaryBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Durum Anketi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "İzleyiciler durum üzerinden oy kullanabilir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            OutlinedTextField(
                value = question,
                onValueChange = { question = it.take(180) },
                label = { Text("Anket sorusu") },
                placeholder = { Text("Örn: Bu hafta sonu ne yapalım?") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_poll_question_input")
            )

            options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = option,
                        onValueChange = { options[index] = it.take(70) },
                        label = { Text("Seçenek ${index + 1}") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_poll_option_$index")
                    )
                    if (options.size > 2) {
                        IconButton(onClick = { options.removeAt(index) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Seçeneği sil")
                        }
                    }
                }
            }

            if (options.size < 4) {
                OutlinedButton(
                    onClick = { options.add("") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Seçenek Ekle (Maks. 4)")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initialQuestion.isNotBlank()) {
                    OutlinedButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Kaldır")
                    }
                }
                Button(
                    onClick = { onSave(question.trim(), cleanOptions) },
                    enabled = canSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("status_poll_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Anketi Ekle", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun StatusStudioSettingsSheet(
    bgColorHex: String,
    onSelectBgColor: (String) -> Unit,
    durationSec: Float,
    maxDurationSec: Int,
    selectedType: StatusType,
    onDurationChange: (Float) -> Unit,
    privacy: StatusPrivacy,
    onPrivacyChange: (StatusPrivacy) -> Unit,
    allowShare: Boolean,
    onAllowShareChange: (Boolean) -> Unit,
    hasCanvasAdjustments: Boolean,
    onResetCanvas: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Durum Ayarları",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // 1. Privacy Section
            var showCloseFriendsNotice by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.statusPrivacy,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPrivacy.entries.forEach { option ->
                            val icon = when (option) {
                                StatusPrivacy.PUBLIC -> Icons.Rounded.Public
                                StatusPrivacy.FOLLOWERS -> Icons.Rounded.Group
                                StatusPrivacy.CLOSE_FRIENDS -> Icons.Rounded.Favorite
                            }
                            FilterChip(
                                selected = privacy == option && option != StatusPrivacy.CLOSE_FRIENDS,
                                onClick = {
                                    if (option == StatusPrivacy.CLOSE_FRIENDS) {
                                        showCloseFriendsNotice = true
                                    } else {
                                        showCloseFriendsNotice = false
                                        onPrivacyChange(option)
                                    }
                                },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue.copy(alpha = 0.18f),
                                    selectedLabelColor = PrimaryBlue,
                                    selectedLeadingIconColor = PrimaryBlue
                                )
                            )
                        }
                    }
                    AnimatedVisibility(visible = showCloseFriendsNotice) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PurpleAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = PurpleAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Yakın Arkadaşlar özelliği şu anda kullanılamıyor, çok yakında yayında!",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PurpleAccent
                                )
                            }
                        }
                    }
                    Text(
                        text = when (privacy) {
                            StatusPrivacy.PUBLIC -> "Tüm İmaChat kullanıcıları durumunu görebilir."
                            StatusPrivacy.FOLLOWERS -> "Yalnızca seni takip eden kişiler görebilir."
                            StatusPrivacy.CLOSE_FRIENDS -> "Tüm İmaChat kullanıcıları durumunu görebilir."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Sharing & Replies Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (allowShare) Icons.Rounded.Share else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (allowShare) Turquoise else ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sohbetlerde Paylaşılabilir",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (allowShare) {
                                    "İzleyiciler bu durumu sohbetlere gönderebilir."
                                } else {
                                    "Bu durum sohbetlerde paylaşılamaz."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = allowShare,
                        onCheckedChange = onAllowShareChange,
                        modifier = Modifier.testTag("status_allow_share_toggle")
                    )
                }
            }

            // 3. Display Duration Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gösterim Süresi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            color = PrimaryBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${durationSec.toInt()} sn",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Slider(
                        value = durationSec.coerceIn(3f, maxDurationSec.toFloat()),
                        onValueChange = onDurationChange,
                        valueRange = 3f..maxDurationSec.toFloat()
                    )
                    val presets = if (selectedType == StatusType.VIDEO) listOf(10, 15, 30, 45, 60) else listOf(5, 10, 15, 20, 30)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = durationSec.toInt() == preset,
                                onClick = { onDurationChange(preset.toFloat()) },
                                label = { Text("$preset sn") }
                            )
                        }
                    }
                }
            }

            // 4. Full Background Palette Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = PurpleAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Arka Plan Rengi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        STATUS_BG_COLORS.forEach { hex ->
                            StudioColorCircle(
                                color = parseColorSafe(hex, PrimaryBlue),
                                selected = bgColorHex == hex,
                                onClick = { onSelectBgColor(hex) }
                            )
                        }
                    }
                }
            }

            if (hasCanvasAdjustments) {
                TextButton(
                    onClick = {
                        onResetCanvas()
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yerleşim ve Yakınlaştırmayı Sıfırla")
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Tamam", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun StudioColorCircle(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    sizeDp: Int = 34
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Seçili renk",
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.48f).dp)
            )
        }
    }
}

internal fun parseColorSafe(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}
