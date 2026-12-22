package com.example.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.ProfileLinkItem
import com.example.core.util.ProfileLinkPlatform
import com.example.core.util.ProfileLinksUtils
import com.example.features.chat.ChatLinkUtils
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise

private fun platformIcon(platform: ProfileLinkPlatform): ImageVector = when (platform) {
    ProfileLinkPlatform.INSTAGRAM -> Icons.Rounded.PhotoCamera
    ProfileLinkPlatform.YOUTUBE -> Icons.Rounded.PlayArrow
    ProfileLinkPlatform.TIKTOK -> Icons.Rounded.MusicNote
    ProfileLinkPlatform.X -> Icons.Rounded.AlternateEmail
    ProfileLinkPlatform.GITHUB -> Icons.Rounded.Code
    ProfileLinkPlatform.LINKEDIN -> Icons.Rounded.WorkOutline
    ProfileLinkPlatform.TELEGRAM -> Icons.AutoMirrored.Rounded.Chat
    ProfileLinkPlatform.WHATSAPP -> Icons.Rounded.Forum
    ProfileLinkPlatform.DISCORD -> Icons.Rounded.Forum
    ProfileLinkPlatform.SPOTIFY -> Icons.Rounded.MusicNote
    ProfileLinkPlatform.WEBSITE -> Icons.Rounded.Language
}

@Composable
private fun platformTintColor(platform: ProfileLinkPlatform): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (platform) {
        ProfileLinkPlatform.X -> if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A)
        ProfileLinkPlatform.GITHUB -> if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
        ProfileLinkPlatform.TIKTOK -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
        else -> Color(platform.accentHex)
    }
}

@Composable
fun ProfileLinksSection(
    rawWebsite: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val links = remember(rawWebsite) { ProfileLinksUtils.parseLinks(rawWebsite) }
    if (links.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_links_section")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (links.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    PrimaryBlue.copy(alpha = 0.08f),
                                    Turquoise.copy(alpha = 0.05f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Bağlantılar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PrimaryBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "${links.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
            }

            links.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    )
                }
                val platform = ProfileLinksUtils.detectPlatform(item.url)
                val accent = platformTintColor(platform)
                val title = ProfileLinksUtils.displayTitleFor(item)
                val subtitle = ProfileLinksUtils.formatDisplayUrl(item.url)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable { ChatLinkUtils.openUrlInBrowser(context, item.url) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("profile_link_item_$index"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = platformIcon(platform),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank() && !subtitle.equals(title, ignoreCase = true)) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Bağlantıyı aç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileLinksEditorSection(
    links: List<ProfileLinkItem>,
    draftLabel: String,
    draftUrl: String,
    onDraftLabelChange: (String) -> Unit,
    onDraftUrlChange: (String) -> Unit,
    onLinksChange: (List<ProfileLinkItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val usedChars = remember(links) { ProfileLinksUtils.estimatedSerializedLength(links) }
    val canAddMore = links.size < ProfileLinksUtils.MAX_LINKS_COUNT && usedChars < ProfileLinksUtils.MAX_SERIALIZED_LENGTH - 6

    val quickLabelSuggestions = remember {
        listOf("Web", "Instagram", "YouTube", "TikTok", "X", "GitHub", "Telegram")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(PrimaryBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Profil Bağlantıları",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${links.size}/${ProfileLinksUtils.MAX_LINKS_COUNT} bağlantı • $usedChars/${ProfileLinksUtils.MAX_SERIALIZED_LENGTH} karakter",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (links.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    links.forEachIndexed { idx, item ->
                        val platform = ProfileLinksUtils.detectPlatform(item.url)
                        val accent = platformTintColor(platform)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = platformIcon(platform),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ProfileLinksUtils.displayTitleFor(item),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ProfileLinksUtils.formatDisplayUrl(item.url),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrimaryBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onLinksChange(links.filterIndexed { i, _ -> i != idx })
                                        errorMessage = null
                                    },
                                    modifier = Modifier.testTag("remove_profile_link_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Bağlantıyı kaldır",
                                        tint = ErrorRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (canAddMore) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickLabelSuggestions.forEach { preset ->
                        val selected = draftLabel.equals(preset, ignoreCase = true)
                        Surface(
                            onClick = { onDraftLabelChange(preset) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) PrimaryBlue.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) PrimaryBlue.copy(alpha = 0.5f)
                                else Color.Transparent
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = draftLabel,
                    onValueChange = { onDraftLabelChange(it.take(24)) },
                    label = { Text("Başlık (isteğe bağlı)") },
                    placeholder = { Text("Örn: Instagram, Portföy") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_link_label_input")
                )
                OutlinedTextField(
                    value = draftUrl,
                    onValueChange = {
                        onDraftUrlChange(it)
                        errorMessage = null
                    },
                    label = { Text("Bağlantı URL'si") },
                    placeholder = { Text("ornek.com veya https://...") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg ->
                        { Text(msg, color = ErrorRed) }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_link_url_input")
                )
                OutlinedButton(
                    onClick = {
                        val normalized = ProfileLinksUtils.normalizeOpenUrl(draftUrl)
                        if (normalized == null) {
                            errorMessage = "Geçerli bir bağlantı girin (ör. imachat.app)."
                            return@OutlinedButton
                        }
                        if (links.any { it.url.equals(normalized, ignoreCase = true) }) {
                            errorMessage = "Bu bağlantı zaten eklendi."
                            return@OutlinedButton
                        }
                        val nextItem = ProfileLinkItem(
                            label = draftLabel.trim().take(24),
                            url = normalized
                        )
                        val candidate = links + nextItem
                        val encoded = ProfileLinksUtils.serializeLinks(candidate)
                        if (ProfileLinksUtils.parseLinks(encoded).size < candidate.size) {
                            errorMessage = "Bağlantı alanı doldu (en fazla ${ProfileLinksUtils.MAX_SERIALIZED_LENGTH} karakter)."
                            return@OutlinedButton
                        }
                        onLinksChange(candidate)
                        onDraftLabelChange("")
                        onDraftUrlChange("")
                        errorMessage = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_profile_link_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bağlantı Ekle", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Maksimum bağlantı sayısına veya karakter sınırına ulaşıldı.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
