package com.example.features.chat

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.unwrapFirestoreMessage
import com.example.core.model.ChatMessage
import com.example.core.model.ChatRoom
import com.example.core.model.MessageType
import com.example.core.model.PublicProfile
import com.example.core.model.StatusStory
import com.example.core.model.UiState
import com.example.core.model.safeEnum
import com.example.core.util.LocationHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

class ChatViewModel(
    private val chatRepository: ChatRepository,
    val currentUserId: String
) : ViewModel() {

    val chatsState: StateFlow<UiState<List<ChatRoom>>> = chatRepository.observeChats(currentUserId)
        .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(unwrapFirestoreMessage(error, "Sohbetler yüklenemedi.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    private val _activeMessages = MutableStateFlow<UiState<List<ChatMessage>>>(UiState.Loading)
    val activeMessages: StateFlow<UiState<List<ChatMessage>>> = _activeMessages.asStateFlow()

    private val _activeChatRoom = MutableStateFlow<ChatRoom?>(null)
    val activeChatRoom: StateFlow<ChatRoom?> = _activeChatRoom.asStateFlow()

    private var messagesJob: Job? = null
    private var roomJob: Job? = null
    private var typingDebounceJob: Job? = null
    private val liveLocationJobs = mutableMapOf<String, Job>()

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    fun openChat(chatId: String) {
        messagesJob?.cancel()
        roomJob?.cancel()
        if (_activeChatRoom.value?.id != chatId) {
            _activeChatRoom.value = null
        }
        _activeMessages.value = UiState.Loading

        roomJob = viewModelScope.launch {
            chatRepository.observeChatRoom(chatId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { room -> _activeChatRoom.value = room }
        }

        messagesJob = viewModelScope.launch {
            chatRepository.observeMessages(chatId, currentUserId)
                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error(unwrapFirestoreMessage(error, "Mesajlar yüklenemedi.")))
                }
                .collect { state -> _activeMessages.value = state }
        }
    }

    fun startDirectChat(
        currentProfile: PublicProfile,
        otherProfile: PublicProfile,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = chatRepository.getOrCreateDirectChat(currentProfile, otherProfile)
            result.onSuccess { chatId -> onReady(chatId) }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Sohbet başlatılamadı.") }
        }
    }

    fun startSelfChat(
        currentProfile: PublicProfile,
        defaultTitle: String = "Siz",
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = chatRepository.getOrCreateSelfChat(currentProfile, defaultTitle)
            result.onSuccess { chatId -> onReady(chatId) }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Sohbet başlatılamadı.") }
        }
    }

    fun updateSelfChatProfile(
        currentProfile: PublicProfile,
        title: String,
        photoUrl: String,
        defaultTitle: String = "Siz"
    ) {
        viewModelScope.launch {
            chatRepository.updateSelfChatProfile(currentProfile, title, photoUrl, defaultTitle)
                .onSuccess { _actionFeedback.value = "Sohbet görünümü güncellendi." }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Güncellenemedi.") }
        }
    }

    fun createGroupChat(
        currentProfile: PublicProfile,
        groupName: String,
        groupDescription: String,
        groupPhotoUrl: String,
        members: List<PublicProfile>,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = chatRepository.createGroupChat(
                currentProfile = currentProfile,
                groupName = groupName,
                groupDescription = groupDescription,
                groupPhotoUrl = groupPhotoUrl,
                members = members
            )
            result.onSuccess { chatId -> onReady(chatId) }
                .onFailure { _actionFeedback.value = it.message ?: "Grup oluşturulamadı." }
        }
    }

    fun sendTextMessage(
        chatRoom: ChatRoom,
        sender: PublicProfile,
        text: String,
        replyTo: ChatMessage? = null
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val result = chatRepository.sendMessage(
                chatRoom = chatRoom,
                senderProfile = sender,
                text = text,
                messageType = MessageType.TEXT,
                replyTo = replyTo
            )
            result.onFailure { _actionFeedback.value = "Mesaj gönderilemedi." }
        }
    }

    fun sendMediaOrFileMessage(
        chatRoom: ChatRoom,
        sender: PublicProfile,
        type: MessageType,
        caption: String,
        mediaUrl: String,
        mediaName: String? = null,
        durationSec: Long? = null
    ) {
        viewModelScope.launch {
            val result = chatRepository.sendMessage(
                chatRoom = chatRoom,
                senderProfile = sender,
                text = caption,
                messageType = type,
                mediaUrl = mediaUrl,
                mediaName = mediaName,
                mediaDurationSec = durationSec
            )
            result.onFailure { _actionFeedback.value = "Medya gönderilemedi." }
        }
    }

    fun sendPollMessage(
        chatRoom: ChatRoom,
        sender: PublicProfile,
        question: String,
        options: List<String>,
        allowMultiple: Boolean = false,
        durationMinutes: Int? = null,
        replyTo: ChatMessage? = null
    ) {
        val cleanQuestion = question.trim()
        val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanQuestion.isEmpty() || cleanOptions.size < 2) {
            _actionFeedback.value = "Anket sorusu ve en az 2 farklı seçenek girmelisiniz."
            return
        }
        viewModelScope.launch {
            val expiresAt = durationMinutes?.takeIf { it > 0 }?.let { mins ->
                Timestamp(Date(System.currentTimeMillis() + mins * 60_000L))
            }
            val result = chatRepository.sendMessage(
                chatRoom = chatRoom,
                senderProfile = sender,
                text = cleanQuestion,
                messageType = MessageType.POLL,
                pollQuestion = cleanQuestion,
                pollOptions = cleanOptions,
                pollAllowMultiple = allowMultiple,
                pollExpiresAt = expiresAt,
                replyTo = replyTo
            )
            result.onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Anket gönderilemedi.") }
        }
    }

    fun sendStatusShareMessage(
        chatRoom: ChatRoom,
        sender: PublicProfile,
        story: StatusStory,
        note: String = "",
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = chatRepository.sendMessage(
                chatRoom = chatRoom,
                senderProfile = sender,
                text = note.trim(),
                messageType = MessageType.STATUS_SHARE,
                sharedStatus = story
            )
            result.onSuccess {
                _actionFeedback.value = "Durum sohbette paylaşıldı."
                onResult(true)
            }.onFailure {
                _actionFeedback.value = unwrapFirestoreMessage(it, "Durum paylaşılamadı.")
                onResult(false)
            }
        }
    }

    fun sendStatusShareToUser(
        sender: PublicProfile,
        targetProfile: PublicProfile,
        story: StatusStory,
        note: String = "",
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = chatRepository.sendStatusShareToUser(
                senderProfile = sender,
                targetProfile = targetProfile,
                story = story,
                note = note
            )
            result.onSuccess {
                _actionFeedback.value = "Durum @${targetProfile.username} ile paylaşıldı."
                onResult(true)
            }.onFailure {
                _actionFeedback.value = unwrapFirestoreMessage(it, "Durum paylaşılamadı.")
                onResult(false)
            }
        }
    }

    fun sendStatusReplyMessage(
        sender: PublicProfile,
        story: StatusStory,
        replyText: String,
        authorProfile: PublicProfile? = null
    ) {
        if (replyText.isBlank() || story.authorUid == sender.uid) return
        viewModelScope.launch {
            chatRepository.sendStatusReplyToAuthor(
                senderProfile = sender,
                story = story,
                replyText = replyText,
                authorProfile = authorProfile
            )
        }
    }

    fun forwardMessage(targetRoom: ChatRoom, sender: PublicProfile, original: ChatMessage) {
        viewModelScope.launch {
            val resolvedType = safeEnum(original.messageType, MessageType.TEXT)
            val embeddedStatus = if (resolvedType == MessageType.STATUS_SHARE || resolvedType == MessageType.STATUS_REPLY) {
                StatusStory(
                    id = original.sharedStatusId,
                    authorDisplayName = original.sharedStatusAuthorName,
                    authorUsername = original.sharedStatusAuthorUsername,
                    statusType = original.sharedStatusType,
                    textContent = original.sharedStatusText,
                    mediaUrl = original.sharedStatusMediaUrl,
                    backgroundColorHex = original.sharedStatusBgHex,
                    textColorHex = original.sharedStatusTextColorHex,
                    pollQuestion = original.sharedStatusPollQuestion,
                    musicTitle = original.sharedStatusMusicTitle,
                    allowShare = true
                )
            } else null
            val result = chatRepository.sendMessage(
                chatRoom = targetRoom,
                senderProfile = sender,
                text = original.text,
                messageType = resolvedType,
                mediaUrl = original.mediaUrl.takeIf { it.isNotBlank() },
                mediaName = original.mediaName.takeIf { it.isNotBlank() },
                mediaDurationSec = original.mediaDurationSec.takeIf { it > 0L },
                pollQuestion = original.pollQuestion.takeIf { it.isNotBlank() },
                pollOptions = original.pollOptions.takeIf { it.isNotEmpty() },
                pollAllowMultiple = if (resolvedType == MessageType.POLL) original.pollAllowMultiple else null,
                locationLat = original.locationLat,
                locationLng = original.locationLng,
                locationTitle = original.locationTitle.takeIf { it.isNotBlank() },
                locationAddress = original.locationAddress.takeIf { it.isNotBlank() },
                locationLive = if (resolvedType == MessageType.LOCATION) false else null,
                locationActive = if (resolvedType == MessageType.LOCATION) true else null,
                forwardedFrom = original.senderName,
                sharedStatus = embeddedStatus
            )
            result.onSuccess { _actionFeedback.value = "Mesaj iletildi." }
                .onFailure { _actionFeedback.value = "Mesaj iletilemedi." }
        }
    }

    fun sendLocationMessage(
        context: Context,
        chatRoom: ChatRoom,
        sender: PublicProfile,
        latitude: Double,
        longitude: Double,
        title: String,
        address: String,
        isLive: Boolean,
        durationMinutes: Int?,
        replyTo: ChatMessage? = null
    ) {
        viewModelScope.launch {
            val expiresAt = durationMinutes?.takeIf { it > 0 }?.let { mins ->
                Timestamp(Date(System.currentTimeMillis() + mins * 60_000L))
            }
            val result = chatRepository.sendMessage(
                chatRoom = chatRoom,
                senderProfile = sender,
                text = title.ifBlank { if (isLive) "Canlı Konum" else "Konum" },
                messageType = MessageType.LOCATION,
                locationLat = latitude,
                locationLng = longitude,
                locationTitle = title.ifBlank { if (isLive) "Canlı Konum" else "Konum" },
                locationAddress = address,
                locationLive = isLive,
                locationActive = true,
                locationExpiresAt = expiresAt,
                replyTo = replyTo
            )
            result.onSuccess { msgId ->
                if (isLive) {
                    startLiveLocationStream(
                        appContext = context.applicationContext,
                        chatId = chatRoom.id,
                        messageId = msgId,
                        expiresAtMs = expiresAt?.toDate()?.time
                    )
                }
            }.onFailure {
                _actionFeedback.value = unwrapFirestoreMessage(it, "Konum paylaşılamadı.")
            }
        }
    }

    private fun startLiveLocationStream(
        appContext: Context,
        chatId: String,
        messageId: String,
        expiresAtMs: Long?
    ) {
        liveLocationJobs[messageId]?.cancel()
        liveLocationJobs[messageId] = viewModelScope.launch {
            if (expiresAtMs != null) {
                launch {
                    val remaining = (expiresAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    delay(remaining)
                    chatRepository.stopLiveLocation(chatId, messageId)
                    liveLocationJobs.remove(messageId)?.cancel()
                }
            }
            LocationHelper.observeLiveLocation(appContext).collect { (lat, lng) ->
                if (expiresAtMs != null && System.currentTimeMillis() >= expiresAtMs) {
                    chatRepository.stopLiveLocation(chatId, messageId)
                    liveLocationJobs.remove(messageId)?.cancel()
                    return@collect
                }
                val pair = LocationHelper.reverseGeocode(appContext, lat, lng)
                chatRepository.updateLiveLocation(chatId, messageId, lat, lng, pair.second)
            }
        }
    }

    fun stopLiveLocation(chatId: String, messageId: String) {
        liveLocationJobs.remove(messageId)?.cancel()
        viewModelScope.launch {
            chatRepository.stopLiveLocation(chatId, messageId)
                .onSuccess { _actionFeedback.value = "Canlı konum paylaşımı durduruldu." }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Konum durdurulamadı.") }
        }
    }

    fun editMessage(chatId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            chatRepository.editMessage(chatId, messageId, newText)
                .onFailure { _actionFeedback.value = it.message ?: "Düzenlenemedi." }
        }
    }

    fun deleteForEveryone(chatId: String, messageId: String) {
        viewModelScope.launch {
            chatRepository.deleteMessageForEveryone(chatId, messageId)
                .onFailure { _actionFeedback.value = "Mesaj silinemedi." }
        }
    }

    fun deleteForMe(chatId: String, messageId: String) {
        viewModelScope.launch {
            chatRepository.deleteMessageForMe(chatId, messageId)
                .onFailure { _actionFeedback.value = "Mesaj gizlenemedi." }
        }
    }

    fun deleteMessagesForMe(chatId: String, messageIds: List<String>) {
        viewModelScope.launch {
            chatRepository.deleteMessagesForMe(chatId, messageIds)
                .onSuccess { _actionFeedback.value = "${messageIds.size} mesaj silindi." }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Mesajlar silinemedi.") }
        }
    }

    fun deleteMessagesForEveryone(chatId: String, messageIds: List<String>) {
        viewModelScope.launch {
            chatRepository.deleteMessagesForEveryone(chatId, messageIds)
                .onSuccess { _actionFeedback.value = "${messageIds.size} mesaj herkes için silindi." }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Mesajlar silinemedi.") }
        }
    }

    fun toggleStarMessage(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            val wasStarred = currentUserId in message.starredByUids
            chatRepository.toggleStarMessage(chatId, message)
                .onSuccess {
                    _actionFeedback.value = if (wasStarred) "Yıldız kaldırıldı." else "Mesaj yıldızlandı."
                }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "Yıldızlama başarısız.") }
        }
    }

    fun setMessagesStarred(chatId: String, messageIds: List<String>, starred: Boolean) {
        viewModelScope.launch {
            chatRepository.setMessagesStarred(chatId, messageIds, starred)
                .onSuccess {
                    _actionFeedback.value = if (starred) {
                        "${messageIds.size} mesaj yıldızlandı."
                    } else {
                        "${messageIds.size} mesajdan yıldız kaldırıldı."
                    }
                }
                .onFailure { _actionFeedback.value = unwrapFirestoreMessage(it, "İşlem başarısız.") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveLocationJobs.values.forEach { it.cancel() }
        liveLocationJobs.clear()
    }

    fun toggleReaction(chatId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            chatRepository.toggleReaction(chatId, message, emoji)
        }
    }

    fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            chatRepository.votePoll(chatId, message, optionIndex)
                .onFailure { _actionFeedback.value = it.message ?: "Oy kullanılamadı." }
        }
    }

    fun markRead(chatRoom: ChatRoom, messages: List<ChatMessage>, readReceiptsEnabled: Boolean) {
        viewModelScope.launch {
            chatRepository.markChatRead(chatRoom, messages, readReceiptsEnabled)
        }
    }

    fun onTypingChanged(chatId: String, typing: Boolean) {
        typingDebounceJob?.cancel()
        viewModelScope.launch {
            chatRepository.setTyping(chatId, typing)
        }
        if (typing) {
            typingDebounceJob = viewModelScope.launch {
                delay(3000)
                chatRepository.setTyping(chatId, false)
            }
        }
    }

    fun togglePin(chatRoom: ChatRoom) = viewModelScope.launch { chatRepository.togglePinChat(chatRoom) }
    fun toggleArchive(chatRoom: ChatRoom) = viewModelScope.launch { chatRepository.toggleArchiveChat(chatRoom) }
    fun toggleMute(chatRoom: ChatRoom) = viewModelScope.launch { chatRepository.toggleMuteChat(chatRoom) }
    fun hideChat(chatId: String) = viewModelScope.launch { chatRepository.hideChat(chatId) }

    fun addGroupMember(chatRoom: ChatRoom, profile: PublicProfile) {
        viewModelScope.launch {
            chatRepository.addGroupMember(chatRoom, profile)
                .onSuccess { _actionFeedback.value = "${profile.displayName} gruba eklendi." }
                .onFailure { _actionFeedback.value = "Üye eklenemedi." }
        }
    }

    fun removeGroupMember(chatRoom: ChatRoom, targetUid: String) {
        viewModelScope.launch {
            chatRepository.removeGroupMember(chatRoom, targetUid)
                .onSuccess { _actionFeedback.value = "Üye gruptan çıkarıldı." }
                .onFailure { _actionFeedback.value = "Üye çıkarılamadı." }
        }
    }

    fun updateGroupDetails(
        chatRoom: ChatRoom,
        groupName: String,
        groupDescription: String,
        groupPhotoUrl: String
    ) {
        viewModelScope.launch {
            chatRepository.updateGroupDetails(chatRoom, groupName, groupDescription, groupPhotoUrl)
                .onSuccess { _actionFeedback.value = "Grup bilgileri güncellendi." }
                .onFailure { _actionFeedback.value = it.message ?: "Grup bilgileri güncellenemedi." }
        }
    }

    fun setOnlyAdminsCanMessage(chatRoom: ChatRoom, onlyAdmins: Boolean) {
        viewModelScope.launch {
            chatRepository.setOnlyAdminsCanMessage(chatRoom, onlyAdmins)
                .onSuccess {
                    _actionFeedback.value = if (onlyAdmins) {
                        "Yalnızca yöneticiler mesaj gönderebilir."
                    } else {
                        "Herkes mesaj gönderebilir."
                    }
                }
                .onFailure { _actionFeedback.value = it.message ?: "Grup mesaj ayarı güncellenemedi." }
        }
    }

    fun transferGroupAdmin(chatRoom: ChatRoom, newAdminUid: String, newAdminName: String) {
        viewModelScope.launch {
            chatRepository.transferGroupAdmin(chatRoom, newAdminUid)
                .onSuccess { _actionFeedback.value = "Yöneticilik tamamen $newAdminName kullanıcısına devredildi." }
                .onFailure { _actionFeedback.value = it.message ?: "Yöneticilik devredilemedi." }
        }
    }
}
