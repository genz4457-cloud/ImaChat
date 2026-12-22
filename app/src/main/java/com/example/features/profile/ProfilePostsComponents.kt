package com.example.features.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatRoom
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.util.DateFormatUtils
import com.example.core.util.MediaUtils
import com.example.core.util.MentionAndPresenceUtils
import com.example.core.util.PostMetaUtils
import com.example.core.util.PostShareLinkUtils
import com.example.ui.components.ImeDismissOnBackEffect
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.imeAwareModalSheetProperties
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfilePostsSection(
    posts: List<ProfilePost>,
    isOwner: Boolean,
    isPrivateLocked: Boolean,
    profileViewModel: ProfileViewModel,
    availableChats: List<ChatRoom> = emptyList(),
    directoryProfiles: List<PublicProfile> = emptyList(),
    onSharePostToChat: (ChatRoom, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onSharePostToUser: (PublicProfile, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onAddPostToStory: ((ProfilePost) -> Unit)? = null,
    onInspectUserProfile: (String) -> Unit = {},
    onAddPostClick: () -> Unit,
    onEditPost: (ProfilePost) -> Unit,
    onDeletePost: (ProfilePost) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val savedPostIds by profileViewModel.savedPostIds.collectAsStateWithLifecycle()
    val blockedUsers by profileViewModel.blockedUsers.collectAsStateWithLifecycle()
    val blockedUids = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }

    var selectedDetailPostId by remember { mutableStateOf<String?>(null) }
    var viewerPost by remember { mutableStateOf<ProfilePost?>(null) }
    var viewerInitialPage by remember { mutableStateOf(0) }
    var deleteCandidate by remember { mutableStateOf<ProfilePost?>(null) }
    var likesSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var commentsSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var shareSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var sendingShareTargetKey by remember { mutableStateOf<String?>(null) }
    var shareErrorMessage by remember { mutableStateOf<String?>(null) }
    var controlsSheetPost by remember { mutableStateOf<ProfilePost?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Collections,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPrivateLocked) strings.postsTitle else "${strings.postsTitle} (${posts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (isOwner) {
                TextButton(
                    onClick = onAddPostClick,
                    modifier = Modifier.testTag("profile_inline_add_post_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.sharePost)
                }
            }
        }

        if (isPrivateLocked) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PurpleAccent.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(PurpleAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = PurpleAccent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = strings.privateAccountBanner,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.privatePostsHidden,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (posts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = PrimaryBlue.copy(alpha = 0.8f),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = strings.noPostsTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isOwner) strings.noPostsSubtitle else strings.otherNoPostsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val sortedPosts = remember(posts) {
                posts.sortedWith(
                    compareByDescending<ProfilePost> {
                        PostMetaUtils.parsePostMeta(it.description).isPinned
                    }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                )
            }
            val postRows = remember(sortedPosts) { sortedPosts.chunked(3) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_posts_grid"),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                postRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowItems.forEach { post ->
                            ProfilePostGridTile(
                                post = post,
                                onClick = { selectedDetailPostId = post.id },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    val activeDetailPost = selectedDetailPostId?.let { id -> posts.firstOrNull { it.id == id } }
    if (activeDetailPost != null) {
        val likes by remember(activeDetailPost.id) {
            profileViewModel.observePostLikes(activeDetailPost.id)
        }.collectAsStateWithLifecycle(emptyList())
        val isLiked = likes.any { it.likerUid == profileViewModel.currentUserId }
        val isSaved = activeDetailPost.id in savedPostIds
        val detailScrollState = rememberScrollState()

        Dialog(
            onDismissRequest = { selectedDetailPostId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 28.dp)
                    .testTag("profile_post_detail_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gönderi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { selectedDetailPostId = null },
                            modifier = Modifier.testTag("profile_post_detail_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.close
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(detailScrollState)
                            .padding(12.dp)
                    ) {
                        ProfilePostCard(
                            post = activeDetailPost,
                            isOwner = isOwner,
                            isLiked = isLiked,
                            isSaved = isSaved,
                            directoryProfiles = directoryProfiles,
                            onPhotoClick = { pageIndex ->
                                viewerPost = activeDetailPost
                                viewerInitialPage = pageIndex
                            },
                            onLikeClick = { profileViewModel.togglePostLike(activeDetailPost) },
                            onLikesCountClick = {
                                if (isOwner || !activeDetailPost.hideLikeCount) {
                                    likesSheetPost = activeDetailPost
                                }
                            },
                            onCommentClick = { commentsSheetPost = activeDetailPost },
                            onShareClick = {
                                if (activeDetailPost.allowShare || isOwner) {
                                    sendingShareTargetKey = null
                                    shareErrorMessage = null
                                    shareSheetPost = activeDetailPost
                                } else {
                                    profileViewModel.showFeedback("Bu gönderide paylaşım kapatılmış.")
                                }
                            },
                            onAddToStoryClick = if (onAddPostToStory != null) {
                                {
                                    if (activeDetailPost.allowShare || isOwner) {
                                        selectedDetailPostId = null
                                        onAddPostToStory(activeDetailPost)
                                    } else {
                                        profileViewModel.showFeedback("Bu gönderide paylaşım kapatılmış.")
                                    }
                                }
                            } else null,
                            onSaveClick = { profileViewModel.toggleSavePost(activeDetailPost) },
                            onTogglePinClick = if (isOwner) {
                                { profileViewModel.togglePostPin(activeDetailPost) }
                            } else null,
                            onTaggedUserClick = { handle ->
                                val target = directoryProfiles.firstOrNull {
                                    it.username.equals(handle, ignoreCase = true)
                                }
                                if (target != null && target.uid != profileViewModel.currentUserId) {
                                    selectedDetailPostId = null
                                    onInspectUserProfile(target.uid)
                                }
                            },
                            onControlsClick = { controlsSheetPost = activeDetailPost },
                            onEditClick = {
                                selectedDetailPostId = null
                                onEditPost(activeDetailPost)
                            },
                            onDeleteClick = {
                                deleteCandidate = activeDetailPost
                            }
                        )
                    }
                }
            }
        }
    }

    viewerPost?.let { post ->
        PostPhotoViewerDialog(
            post = post,
            initialPage = viewerInitialPage,
            onDismiss = { viewerPost = null }
        )
    }

    likesSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        val likes by remember(livePost.id) {
            profileViewModel.observePostLikes(livePost.id)
        }.collectAsStateWithLifecycle(emptyList())
        PostLikesSheet(
            likes = likes,
            onUserClick = { uid ->
                likesSheetPost = null
                if (uid != profileViewModel.currentUserId) {
                    onInspectUserProfile(uid)
                }
            },
            onDismiss = { likesSheetPost = null }
        )
    }

    commentsSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        val comments by remember(livePost.id) {
            profileViewModel.observePostComments(livePost.id)
        }.collectAsStateWithLifecycle(emptyList())
        PostCommentsSheet(
            post = livePost,
            isOwner = isOwner,
            currentUserId = profileViewModel.currentUserId,
            comments = comments,
            onSendComment = { text ->
                profileViewModel.addPostComment(livePost, text)
            },
            onDeleteComment = { commentId ->
                profileViewModel.deletePostComment(livePost.id, commentId)
            },
            onTogglePinComment = { commentId ->
                profileViewModel.toggleCommentPin(livePost, commentId)
            },
            onUserClick = { uid ->
                commentsSheetPost = null
                if (uid != profileViewModel.currentUserId) {
                    onInspectUserProfile(uid)
                }
            },
            onDismiss = { commentsSheetPost = null }
        )
    }

    shareSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        PostShareSheet(
            post = livePost,
            currentUserId = profileViewModel.currentUserId,
            chats = availableChats,
            directoryProfiles = directoryProfiles,
            blockedUids = blockedUids,
            sendingTargetKey = sendingShareTargetKey,
            errorMessage = shareErrorMessage,
            onShareToChat = { room, note ->
                sendingShareTargetKey = "chat_${room.id}"
                shareErrorMessage = null
                onSharePostToChat(room, livePost, note) { ok, err ->
                    sendingShareTargetKey = null
                    if (ok) {
                        profileViewModel.recordPostShare(livePost.id)
                        shareSheetPost = null
                    } else {
                        shareErrorMessage = err ?: "Gönderi paylaşılamadı."
                    }
                }
            },
            onShareToUser = { user, note ->
                sendingShareTargetKey = "user_${user.uid}"
                shareErrorMessage = null
                onSharePostToUser(user, livePost, note) { ok, err ->
                    sendingShareTargetKey = null
                    if (ok) {
                        profileViewModel.recordPostShare(livePost.id)
                        shareSheetPost = null
                    } else {
                        shareErrorMessage = err ?: "Gönderi paylaşılamadı."
                    }
                }
            },
            onShareToStory = if (onAddPostToStory != null) {
                {
                    shareSheetPost = null
                    onAddPostToStory(livePost)
                }
            } else null,
            onSystemShare = {
                val postUrl = PostShareLinkUtils.buildPostUrl(livePost.id)
                if (postUrl.isNotBlank()) {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, postUrl)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Gönderi Bağlantısını Paylaş"))
                        profileViewModel.recordPostShare(livePost.id)
                    }
                }
                shareSheetPost = null
            },
            onDismiss = {
                sendingShareTargetKey = null
                shareErrorMessage = null
                shareSheetPost = null
            }
        )
    }

    controlsSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        PostControlsSheet(
            post = livePost,
            onSaveControls = { hideLikes, hideComments, hideShares, allowComments, allowShare ->
                profileViewModel.updatePostControls(
                    postId = livePost.id,
                    hideLikeCount = hideLikes,
                    hideCommentCount = hideComments,
                    hideShareCount = hideShares,
                    allowComments = allowComments,
                    allowShare = allowShare
                ) {
                    controlsSheetPost = null
                }
            },
            onDismiss = { controlsSheetPost = null }
        )
    }

    deleteCandidate?.let { post ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.deletePost) },
            text = { Text(strings.deletePostConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePost(post)
                        deleteCandidate = null
                    }
                ) {
                    Text(strings.delete, color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun ProfilePostGridTile(
    post: ProfilePost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val photos = post.imageUrls
    val hasPhoto = photos.isNotEmpty()
    val meta = remember(post.description) { PostMetaUtils.parsePostMeta(post.description) }
    val taggedHandles = remember(meta, post.title) {
        PostMetaUtils.resolveAllTaggedHandles(meta, post.title, meta.cleanDescription)
    }
    val fallbackPalette = remember(post.id) {
        when (kotlin.math.abs(post.id.hashCode()) % 3) {
            0 -> listOf(PrimaryBlue, Turquoise)
            1 -> listOf(PurpleAccent, PrimaryBlue)
            else -> listOf(Color(0xFF0F766E), PrimaryBlue)
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (hasPhoto) {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                } else {
                    Brush.linearGradient(fallbackPalette)
                }
            )
            .clickable(onClick = onClick)
            .testTag("profile_post_grid_item_${post.id}")
    ) {
        if (hasPhoto) {
            AsyncImage(
                model = photos.first(),
                contentDescription = post.title.ifBlank { strings.photo },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (post.title.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                            )
                        )
                        .padding(
                            start = 6.dp,
                            end = if (taggedHandles.isNotEmpty()) 34.dp else 6.dp,
                            top = 5.dp,
                            bottom = 5.dp
                        )
                ) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (photos.size > 1) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Collections,
                            contentDescription = "Çoklu fotoğraf",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = photos.size.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = post.title.ifBlank { meta.cleanDescription.ifBlank { "Gönderi" } },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (meta.isPinned) {
            Surface(
                shape = CircleShape,
                color = PrimaryBlue.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .size(22.dp)
                    .testTag("profile_post_grid_pin_${post.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Sabitli gönderi",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        if (taggedHandles.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.66f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .testTag("profile_post_grid_tags_${post.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlternateEmail,
                        contentDescription = "Etiketlenen kişiler",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = taggedHandles.size.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePostCard(
    post: ProfilePost,
    isOwner: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    directoryProfiles: List<PublicProfile> = emptyList(),
    onPhotoClick: (Int) -> Unit,
    onAuthorClick: (() -> Unit)? = null,
    onLikeClick: () -> Unit,
    onLikesCountClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToStoryClick: (() -> Unit)? = null,
    onSaveClick: () -> Unit,
    onTogglePinClick: (() -> Unit)? = null,
    onTaggedUserClick: (String) -> Unit = {},
    onControlsClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val photos = post.imageUrls
    val pagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) })
    val postMeta = remember(post.description) { PostMetaUtils.parsePostMeta(post.description) }
    val taggedHandles = remember(postMeta, post.title) {
        PostMetaUtils.resolveAllTaggedHandles(postMeta, post.title, postMeta.cleanDescription)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (postMeta.isPinned) 1.2.dp else 1.dp,
            color = if (postMeta.isPinned) PrimaryBlue.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_post_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .then(if (onAuthorClick != null) Modifier.clickable(onClick = onAuthorClick) else Modifier)
                ) {
                    UserAvatar(
                        photoUrl = post.authorPhotoUrl,
                        displayName = post.authorDisplayName,
                        size = 36.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.authorDisplayName.ifBlank { post.authorUsername },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VerifiedAccountBadge(username = post.authorUsername, iconSize = 15.dp)
                        }
                        Text(
                            text = DateFormatUtils.formatChatListTime(post.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isOwner) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onTogglePinClick != null) {
                            IconButton(
                                onClick = onTogglePinClick,
                                modifier = Modifier.testTag("pin_post_${post.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (postMeta.isPinned) "Sabitlemeyi kaldır" else "Profilde sabitle",
                                    tint = if (postMeta.isPinned) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onControlsClick,
                            modifier = Modifier.testTag("controls_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Gönderi ayarları",
                                tint = Turquoise,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.testTag("edit_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.editPost,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.testTag("delete_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.deletePost,
                                tint = ErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (postMeta.isPinned) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PrimaryBlue.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, PrimaryBlue.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 8.dp)
                        .testTag("pinned_post_badge_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Sabitli gönderi",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                    }
                }
            }

            // Single photo or swipeable photo carousel
            if (photos.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        AsyncImage(
                            model = photos[page],
                            contentDescription = post.title.ifBlank { strings.photo },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onPhotoClick(page) }
                        )
                    }
                    if (photos.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.62f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1}/${photos.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (photos.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(photos.size) { index ->
                            val active = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(if (active) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) PrimaryBlue
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }
                }
            }

            if (post.title.isNotBlank() || postMeta.cleanDescription.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (post.title.isNotBlank()) {
                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (postMeta.cleanDescription.isNotBlank()) {
                        Text(
                            text = postMeta.cleanDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (taggedHandles.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 8.dp)
                        .testTag("post_tagged_users_${post.id}"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    taggedHandles.forEach { handle ->
                        val resolvedProfile = directoryProfiles.firstOrNull {
                            it.username.equals(handle, ignoreCase = true)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Turquoise.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, Turquoise.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTaggedUserClick(handle) }
                                .testTag("post_tagged_chip_${handle}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AlternateEmail,
                                    contentDescription = null,
                                    tint = Turquoise,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = resolvedProfile?.username?.ifBlank { handle } ?: handle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Turquoise,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!post.allowComments || !post.allowShare) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!post.allowComments) {
                        PostLockBadge(text = "Yorumlar kapalı")
                    }
                    if (!post.allowShare) {
                        PostLockBadge(text = "Paylaşım kapalı")
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // Interactive Action Bar: Like, Comment, Share, Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Like
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .padding(end = 4.dp)
                    ) {
                        IconButton(
                            onClick = onLikeClick,
                            modifier = Modifier.testTag("like_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Beğen",
                                tint = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        val likeText = when {
                            post.hideLikeCount && !isOwner -> null
                            post.hideLikeCount && isOwner -> "Gizli (${post.likesCount})"
                            else -> "${post.likesCount}"
                        }
                        if (likeText != null) {
                            Text(
                                text = likeText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable(onClick = onLikesCountClick)
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                    .testTag("like_count_post_${post.id}")
                            )
                        }
                    }

                    // Comment
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onCommentClick)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("comment_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "Yorumlar",
                            tint = if (post.allowComments) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(21.dp)
                        )
                        val commentText = when {
                            post.hideCommentCount && !isOwner -> null
                            post.hideCommentCount && isOwner -> "Gizli (${post.commentsCount})"
                            else -> "${post.commentsCount}"
                        }
                        if (commentText != null) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = commentText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Share
                    val shareAllowed = post.allowShare || isOwner
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .alpha(if (shareAllowed) 1f else 0.45f)
                            .clickable(onClick = onShareClick)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("share_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Paylaş",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        val shareText = when {
                            !shareAllowed -> null
                            post.hideShareCount && !isOwner -> null
                            post.hideShareCount && isOwner -> "Gizli (${post.sharesCount})"
                            else -> "${post.sharesCount}"
                        }
                        if (shareText != null) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = shareText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    // Add to Story
                    if (onAddToStoryClick != null) {
                        IconButton(
                            onClick = onAddToStoryClick,
                            modifier = Modifier
                                .alpha(if (shareAllowed) 1f else 0.45f)
                                .testTag("add_post_to_story_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "Hikayeye ekle",
                                tint = Turquoise,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // Save Bookmark
                IconButton(
                    onClick = onSaveClick,
                    modifier = Modifier.testTag("save_post_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isSaved) "Kaydedilenlerden çıkar" else "Kaydet",
                        tint = if (isSaved) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PostLockBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PurpleAccent.copy(alpha = 0.1f),
        border = BorderStroke(0.8.dp, PurpleAccent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = PurpleAccent,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = PurpleAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostComposerSheet(
    initialImages: List<String>,
    editingPost: ProfilePost? = null,
    candidateProfiles: List<PublicProfile> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        images: List<String>,
        hideLikeCount: Boolean,
        hideCommentCount: Boolean,
        hideShareCount: Boolean,
        allowComments: Boolean,
        allowShare: Boolean
    ) -> Unit,
    onDeleteExisting: ((String) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()

    val initialMeta = remember(editingPost?.id, editingPost?.description) {
        PostMetaUtils.parsePostMeta(editingPost?.description.orEmpty())
    }

    val images = remember(editingPost?.id, initialImages) {
        mutableStateListOf<String>().apply {
            addAll((editingPost?.imageUrls ?: initialImages).take(6))
        }
    }
    var title by remember(editingPost?.id) { mutableStateOf(editingPost?.title ?: "") }
    var description by remember(editingPost?.id) { mutableStateOf(initialMeta.cleanDescription) }
    var isPinned by remember(editingPost?.id) { mutableStateOf(initialMeta.isPinned) }
    val taggedHandles = remember(editingPost?.id) {
        mutableStateListOf<String>().apply {
            addAll(initialMeta.taggedUsernames)
        }
    }
    var showTagPicker by remember { mutableStateOf(false) }
    var hideLikeCount by remember(editingPost?.id) { mutableStateOf(editingPost?.hideLikeCount ?: false) }
    var hideCommentCount by remember(editingPost?.id) { mutableStateOf(editingPost?.hideCommentCount ?: false) }
    var hideShareCount by remember(editingPost?.id) { mutableStateOf(editingPost?.hideShareCount ?: false) }
    var allowComments by remember(editingPost?.id) { mutableStateOf(editingPost?.allowComments ?: true) }
    var allowShare by remember(editingPost?.id) { mutableStateOf(editingPost?.allowShare ?: true) }
    var isProcessingImages by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val activeMentionQuery = remember(description) {
        MentionAndPresenceUtils.findActiveMentionQuery(description)
    }
    val mentionSuggestions = remember(activeMentionQuery, candidateProfiles) {
        val q = activeMentionQuery ?: return@remember emptyList()
        val normQ = MentionAndPresenceUtils.normalizeUsername(q.query)
        candidateProfiles
            .asSequence()
            .filter { it.username.isNotBlank() && !it.accountFrozen }
            .filter {
                normQ.isEmpty() ||
                    MentionAndPresenceUtils.normalizeUsername(it.username).contains(normQ) ||
                    it.displayName.lowercase().contains(normQ)
            }
            .distinctBy { MentionAndPresenceUtils.normalizeUsername(it.username) }
            .take(6)
            .toList()
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remainingSlots = (6 - images.size).coerceAtLeast(0)
            val targets = uris.take(remainingSlots)
            if (targets.isNotEmpty()) {
                isProcessingImages = true
                scope.launch {
                    val encodedList = withContext(Dispatchers.IO) {
                        targets.mapNotNull { uri ->
                            MediaUtils.compressImageUriToDataUrl(
                                context = context,
                                uri = uri,
                                maxDimension = 640,
                                quality = 70,
                                maxBytes = 75_000
                            )
                        }
                    }
                    images.addAll(encodedList)
                    isProcessingImages = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        properties = imeAwareModalSheetProperties(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        ImeDismissOnBackEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (editingPost != null) strings.editPost else strings.sharePost,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${images.size}/6 ${strings.photo}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                itemsIndexed(images) { index, imgUrl ->
                    Box(
                        modifier = Modifier
                            .size(width = 132.dp, height = 160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = imgUrl,
                            contentDescription = "${strings.photo} ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                if (index in images.indices) {
                                    images.removeAt(index)
                                }
                            },
                            shape = CircleShape,
                            color = ErrorRed.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .testTag("remove_post_photo_$index")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.delete,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (images.size > 1) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val item = images.removeAt(index)
                                            images.add(index - 1, item)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index < images.lastIndex) {
                                            val item = images.removeAt(index)
                                            images.add(index + 1, item)
                                        }
                                    },
                                    enabled = index < images.lastIndex,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                if (images.size < 6) {
                    item {
                        Surface(
                            onClick = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = PrimaryBlue.copy(alpha = 0.08f),
                            border = BorderStroke(1.5.dp, PrimaryBlue.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(width = 120.dp, height = 160.dp)
                                .testTag("post_add_more_photos_button")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (isProcessingImages) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = strings.addMorePhotos,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (images.isEmpty()) strings.selectPhotosFromGallery else strings.addMorePhotos,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryBlue,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it },
                label = { Text(strings.postTitleLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 820) description = it },
                label = { Text(strings.postDescriptionLabel) },
                placeholder = { Text("Açıklama yaz veya @kullanıcıadı ile etiketle") },
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_description_input")
            )

            if (activeMentionQuery != null && mentionSuggestions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_mention_suggestions")
                ) {
                    items(mentionSuggestions, key = { it.uid }) { user ->
                        val handle = MentionAndPresenceUtils.normalizeUsername(user.username)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PrimaryBlue.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    description = MentionAndPresenceUtils.applyMentionSuggestion(
                                        text = description,
                                        query = activeMentionQuery,
                                        insertHandle = user.username
                                    ).take(820)
                                    if (handle.isNotEmpty() && handle !in taggedHandles && taggedHandles.size < PostMetaUtils.MAX_TAGGED_USERS) {
                                        taggedHandles.add(handle)
                                    }
                                }
                                .testTag("post_mention_option_$handle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName,
                                    size = 22.dp
                                )
                                Text(
                                    text = "@${user.username}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue
                                )
                            }
                        }
                    }
                }
            }

            // Kişi Etiketle card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                tint = Turquoise,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Kişi Etiketle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (taggedHandles.isEmpty()) "Gönderiye kişi ekle"
                                    else "${taggedHandles.size}/${PostMetaUtils.MAX_TAGGED_USERS} kişi etiketlendi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = { showTagPicker = true },
                            enabled = candidateProfiles.isNotEmpty(),
                            modifier = Modifier.testTag("post_tag_people_button")
                        ) {
                            Text(if (taggedHandles.isEmpty()) "Seç" else "Düzenle")
                        }
                    }

                    if (taggedHandles.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            taggedHandles.forEach { handle ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Turquoise.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, Turquoise.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { taggedHandles.remove(handle) }
                                        .testTag("post_remove_tag_$handle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "@$handle",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Turquoise
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Etiketi kaldır",
                                            tint = Turquoise,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Profilde Sabitle switch card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isPinned) PrimaryBlue.copy(alpha = 0.09f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isPinned) PrimaryBlue.copy(alpha = 0.38f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isPinned = !isPinned }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isPinned) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Profilde Sabitle",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Profil ızgarasında en üstte görünür",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        modifier = Modifier.testTag("post_pin_switch")
                    )
                }
            }

            PostControlsCard(
                hideLikeCount = hideLikeCount,
                hideCommentCount = hideCommentCount,
                hideShareCount = hideShareCount,
                allowComments = allowComments,
                allowShare = allowShare,
                onHideLikeCountChange = { hideLikeCount = it },
                onHideCommentCountChange = { hideCommentCount = it },
                onHideShareCountChange = { hideShareCount = it },
                onAllowCommentsChange = { allowComments = it },
                onAllowShareChange = { allowShare = it }
            )

            Button(
                onClick = {
                    val encodedDescription = PostMetaUtils.encodePostDescription(
                        cleanDescription = description,
                        isPinned = isPinned,
                        taggedUsernames = taggedHandles.toList(),
                        pinnedCommentIds = initialMeta.pinnedCommentIds
                    )
                    onSave(
                        title,
                        encodedDescription,
                        images.toList(),
                        hideLikeCount,
                        hideCommentCount,
                        hideShareCount,
                        allowComments,
                        allowShare
                    )
                },
                enabled = images.isNotEmpty() && !isProcessingImages,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("post_save_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (editingPost != null) strings.save else strings.publish,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (editingPost != null && onDeleteExisting != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_editor_delete_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.deletePost, color = ErrorRed)
                }
            }
        }
    }

    if (showDeleteConfirm && editingPost != null && onDeleteExisting != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deletePost) },
            text = { Text(strings.deletePostConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteExisting(editingPost.id)
                    }
                ) {
                    Text(strings.delete, color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showTagPicker) {
        PostTagUsersSheet(
            candidateProfiles = candidateProfiles,
            selectedHandles = taggedHandles.toSet(),
            onToggleHandle = { handle ->
                if (handle in taggedHandles) {
                    taggedHandles.remove(handle)
                } else if (taggedHandles.size < PostMetaUtils.MAX_TAGGED_USERS) {
                    taggedHandles.add(handle)
                }
            },
            onDismiss = { showTagPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostTagUsersSheet(
    candidateProfiles: List<PublicProfile>,
    selectedHandles: Set<String>,
    onToggleHandle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(candidateProfiles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        candidateProfiles
            .filter { it.username.isNotBlank() && !it.accountFrozen }
            .filter {
                q.isEmpty() ||
                    it.username.lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q)
            }
            .distinctBy { MentionAndPresenceUtils.normalizeUsername(it.username) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        properties = imeAwareModalSheetProperties(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        ImeDismissOnBackEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Kişi Etiketle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${selectedHandles.size}/${PostMetaUtils.MAX_TAGGED_USERS} kişi seçili",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("post_tag_picker_done")
                ) {
                    Text("Tamam", fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Kullanıcı ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_tag_picker_search")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.uid }) { user ->
                    val handle = MentionAndPresenceUtils.normalizeUsername(user.username)
                    val isSelected = handle in selectedHandles
                    val canSelect = isSelected || selectedHandles.size < PostMetaUtils.MAX_TAGGED_USERS
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) PrimaryBlue.copy(alpha = 0.10f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = canSelect) { onToggleHandle(handle) }
                            .testTag("post_tag_picker_user_$handle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName,
                                    size = 38.dp
                                )
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.displayName.ifBlank { user.username },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        VerifiedAccountBadge(username = user.username, iconSize = 14.dp)
                                    }
                                    Text(
                                        text = "@${user.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Seçili",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

