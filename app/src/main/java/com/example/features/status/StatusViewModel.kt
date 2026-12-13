package com.example.features.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.unwrapFirestoreMessage
import com.example.core.model.PublicProfile
import com.example.core.model.StatusComment
import com.example.core.model.StatusLike
import com.example.core.model.StatusMusicTrack
import com.example.core.model.StatusOverlayItem
import com.example.core.model.StatusPrivacy
import com.example.core.model.StatusStory
import com.example.core.model.StatusType
import com.example.core.model.StatusView
import com.example.core.model.TextAlignOption
import com.example.core.model.TextPositionOption
import com.example.core.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StatusViewModel(
    private val repository: StatusRepository,
    val currentUserId: String
) : ViewModel() {

    init {
        viewModelScope.launch {
            while (true) {
                repository.deleteExpiredOwnStatuses(currentUserId)
                delay(60_000L)
            }
        }
    }

    val statusesState: StateFlow<UiState<List<StatusStory>>> = repository.observeActiveStatuses(currentUserId)
        .map<List<StatusStory>, UiState<List<StatusStory>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(unwrapFirestoreMessage(error, "Durumlar yüklenemedi.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    fun showFeedback(message: String) {
        _feedback.value = message
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun observeViews(statusId: String, authorUid: String) =
        repository.observeViews(statusId, authorUid).catch { emit(emptyList<StatusView>()) }

    fun observeLikes(statusId: String, visibilityPublic: Boolean, authorUid: String) =
        repository.observeLikes(statusId, visibilityPublic, authorUid).catch { emit(emptyList<StatusLike>()) }

    fun observeComments(statusId: String, visibilityPublic: Boolean, authorUid: String) =
        repository.observeComments(statusId, visibilityPublic, authorUid).catch { emit(emptyList<StatusComment>()) }

    fun publishTextStatus(
        author: PublicProfile,
        text: String,
        fontSizeSp: Int,
        textColorHex: String,
        backgroundColorHex: String,
        textAlign: TextAlignOption,
        textPosition: TextPositionOption,
        privacy: StatusPrivacy,
        followerUids: List<String>,
        textScale: Double = 1.0,
        textOffsetX: Double = 0.0,
        textOffsetY: Double = 0.0,
        durationSec: Int = 10,
        music: StatusMusicTrack? = null,
        overlays: List<StatusOverlayItem> = emptyList(),
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList(),
        pollOffsetX: Double = 0.0,
        pollOffsetY: Double = 0.0,
        pollScale: Double = 1.0,
        allowShare: Boolean = true,
        onSuccess: () -> Unit
    ) {
        val hasPoll = pollQuestion.isNotBlank() && pollOptions.count { it.isNotBlank() } >= 2
        if (text.isBlank() && overlays.isEmpty() && !hasPoll && music == null) {
            _feedback.value = "Durum içeriği boş olamaz."
            return
        }
        if (_isPublishing.value) return
        viewModelScope.launch {
            _isPublishing.value = true
            try {
                repository.publishStatus(
                    author, StatusType.TEXT, text, null, fontSizeSp,
                    textColorHex, backgroundColorHex, textAlign, textPosition, privacy, followerUids,
                    textScale = textScale, textOffsetX = textOffsetX, textOffsetY = textOffsetY,
                    durationSec = durationSec.coerceIn(3, 30),
                    music = music,
                    overlays = overlays,
                    pollQuestion = pollQuestion,
                    pollOptions = pollOptions,
                    pollOffsetX = pollOffsetX,
                    pollOffsetY = pollOffsetY,
                    pollScale = pollScale,
                    allowShare = allowShare
                ).onSuccess {
                    _feedback.value = "Durum paylaşıldı."
                    onSuccess()
                }.onFailure {
                    _feedback.value = unwrapFirestoreMessage(it, "Durum paylaşılamadı.")
                }
            } finally {
                _isPublishing.value = false
            }
        }
    }

    fun publishMediaStatus(
        author: PublicProfile,
        type: StatusType,
        caption: String,
        mediaUrl: String,
        privacy: StatusPrivacy,
        followerUids: List<String>,
        textColorHex: String = "#FFFFFF",
        backgroundColorHex: String = "#142D4E",
        fontSizeSp: Int = 22,
        mediaScale: Double = 1.0,
        mediaOffsetX: Double = 0.0,
        mediaOffsetY: Double = 0.0,
        textScale: Double = 1.0,
        textOffsetX: Double = 0.0,
        textOffsetY: Double = 0.0,
        durationSec: Int = 10,
        music: StatusMusicTrack? = null,
        overlays: List<StatusOverlayItem> = emptyList(),
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList(),
        pollOffsetX: Double = 0.0,
        pollOffsetY: Double = 0.0,
        pollScale: Double = 1.0,
        allowShare: Boolean = true,
        onSuccess: () -> Unit
    ) {
        if (_isPublishing.value) return
        val maxDuration = if (type == StatusType.VIDEO) 60 else 30
        viewModelScope.launch {
            _isPublishing.value = true
            try {
                repository.publishStatus(
                    author, type, caption, mediaUrl, fontSizeSp,
                    textColorHex, backgroundColorHex, TextAlignOption.CENTER, TextPositionOption.CENTER, privacy, followerUids,
                    mediaScale = mediaScale, mediaOffsetX = mediaOffsetX, mediaOffsetY = mediaOffsetY,
                    textScale = textScale, textOffsetX = textOffsetX, textOffsetY = textOffsetY,
                    durationSec = durationSec.coerceIn(3, maxDuration),
                    music = music,
                    overlays = overlays,
                    pollQuestion = pollQuestion,
                    pollOptions = pollOptions,
                    pollOffsetX = pollOffsetX,
                    pollOffsetY = pollOffsetY,
                    pollScale = pollScale,
                    allowShare = allowShare
                ).onSuccess {
                    _feedback.value = "Durum paylaşıldı."
                    onSuccess()
                }.onFailure {
                    _feedback.value = unwrapFirestoreMessage(it, "Durum paylaşılamadı.")
                }
            } finally {
                _isPublishing.value = false
            }
        }
    }

    fun recordView(story: StatusStory, viewer: PublicProfile) {
        viewModelScope.launch { repository.recordView(story, viewer) }
    }

    fun toggleLike(story: StatusStory, liker: PublicProfile) {
        viewModelScope.launch { repository.toggleLike(story, liker) }
    }

    fun votePoll(story: StatusStory, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(story, optionIndex)
                .onFailure { _feedback.value = "Oy kaydedilemedi." }
        }
    }

    fun toggleAllowShare(story: StatusStory) {
        val next = !story.allowShare
        viewModelScope.launch {
            repository.updateAllowShare(story.id, next)
                .onSuccess {
                    _feedback.value = if (next) "Durum paylaşımı açıldı." else "Durum paylaşımı kapatıldı."
                }
                .onFailure {
                    _feedback.value = "Paylaşım ayarı güncellenemedi."
                }
        }
    }

    fun addComment(story: StatusStory, commenter: PublicProfile, text: String) {
        viewModelScope.launch {
            repository.addComment(story, commenter, text)
                .onFailure { _feedback.value = it.message ?: "Yorum gönderilemedi." }
        }
    }

    fun deleteStatus(statusId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteStatus(statusId)
                .onSuccess {
                    _feedback.value = "Durum silindi."
                    onDone()
                }
        }
    }
}
