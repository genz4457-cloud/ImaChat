package com.example.features.chat

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.model.ChatMessage
import com.example.core.model.ChatRoom
import com.example.core.model.ChatType
import com.example.core.model.MessageType
import com.example.core.model.PublicProfile
import com.example.core.model.StatusStory
import com.example.core.model.StatusType
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Oturum açık değil.")

    fun observeChats(uid: String): Flow<List<ChatRoom>> {
        return db.collection("chats")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { uid !in it.hiddenByUids }
                    .sortedWith(
                        compareByDescending<ChatRoom> { uid in it.pinnedByUids }
                            .thenByDescending { it.lastMessageAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                    )
            }
    }

    fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> {
        return db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { uid !in it.deletedForUids }
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
    }

    fun observeChatRoom(chatId: String): Flow<ChatRoom?> {
        return db.collection("chats").document(chatId)
            .snapshots()
            .map { it.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    }

    suspend fun getOrCreateDirectChat(
        currentProfile: PublicProfile,
        otherProfile: PublicProfile
    ): Result<String> {
        val uid = requireUid()
        if (otherProfile.uid == uid) {
            return Result.failure(IllegalArgumentException("Kendinizle sohbet başlatamazsınız."))
        }
        val sortedIds = listOf(uid, otherProfile.uid).sorted()
        val chatId = "dm_${sortedIds[0]}_${sortedIds[1]}"
        val path = "chats/$chatId"

        return try {
            val blockedSnap = db.collection("users").document(uid)
                .collection("blocked_users").document(otherProfile.uid).get().await()
            if (blockedSnap.exists()) {
                return Result.failure(IllegalStateException("Bu kullanıcıyı engellediniz. Mesaj göndermek için önce engeli kaldırın."))
            }

            val docRef = db.collection("chats").document(chatId)
            val existing = docRef.get().await()
            val summaries = mapOf(
                uid to mapOf(
                    "displayName" to currentProfile.displayName,
                    "username" to currentProfile.username,
                    "photoUrl" to currentProfile.photoUrl,
                    "onlineNow" to currentProfile.onlineNow
                ),
                otherProfile.uid to mapOf(
                    "displayName" to otherProfile.displayName,
                    "username" to otherProfile.username,
                    "photoUrl" to otherProfile.photoUrl,
                    "onlineNow" to otherProfile.onlineNow
                )
            )
            if (!existing.exists()) {
                val payload = mapOf(
                    "chatType" to ChatType.DIRECT.name,
                    "createdBy" to uid,
                    "groupName" to "",
                    "groupDescription" to "",
                    "groupPhotoUrl" to "",
                    "onlyAdminsCanMessage" to false,
                    "memberUids" to sortedIds,
                    "adminUids" to sortedIds,
                    "memberSummaries" to summaries,
                    "pinnedByUids" to emptyList<String>(),
                    "archivedByUids" to emptyList<String>(),
                    "mutedByUids" to emptyList<String>(),
                    "hiddenByUids" to emptyList<String>(),
                    "typingUids" to emptyList<String>(),
                    "unreadCounts" to mapOf(uid to 0L, otherProfile.uid to 0L),
                    "lastMessageText" to "",
                    "lastMessageType" to MessageType.TEXT.name,
                    "lastMessageSenderId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val existingAdmins = (existing.get("adminUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val updatePayload = if (uid in existingAdmins) {
                    mapOf(
                        "hiddenByUids" to FieldValue.arrayRemove(uid),
                        "memberSummaries" to summaries,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(
                        "hiddenByUids" to FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                docRef.update(updatePayload).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun getOrCreateSelfChat(
        currentProfile: PublicProfile,
        defaultTitle: String = "Siz"
    ): Result<String> {
        val uid = requireUid()
        val chatId = "self_$uid"
        val path = "chats/$chatId"
        return try {
            val docRef = db.collection("chats").document(chatId)
            val existing = docRef.get().await()
            val summary = mapOf(
                uid to mapOf(
                    "displayName" to currentProfile.displayName,
                    "username" to currentProfile.username,
                    "photoUrl" to currentProfile.photoUrl,
                    "onlineNow" to currentProfile.onlineNow
                )
            )
            if (!existing.exists()) {
                val payload = mapOf(
                    "chatType" to ChatType.DIRECT.name,
                    "createdBy" to uid,
                    "groupName" to defaultTitle.trim().ifBlank { "Siz" }.take(80),
                    "groupDescription" to "",
                    "groupPhotoUrl" to currentProfile.photoUrl,
                    "onlyAdminsCanMessage" to false,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "memberSummaries" to summary,
                    "pinnedByUids" to emptyList<String>(),
                    "archivedByUids" to emptyList<String>(),
                    "mutedByUids" to emptyList<String>(),
                    "hiddenByUids" to emptyList<String>(),
                    "typingUids" to emptyList<String>(),
                    "unreadCounts" to mapOf(uid to 0L),
                    "lastMessageText" to "",
                    "lastMessageType" to MessageType.TEXT.name,
                    "lastMessageSenderId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "hiddenByUids" to FieldValue.arrayRemove(uid),
                        "memberSummaries" to summary,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSelfChatProfile(
        currentProfile: PublicProfile,
        title: String,
        photoUrl: String,
        defaultTitle: String = "Siz"
    ): Result<Unit> {
        val uid = requireUid()
        val chatId = "self_$uid"
        val path = "chats/$chatId"
        val resolvedTitle = title.trim().ifBlank { defaultTitle }.take(80)
        return try {
            val docRef = db.collection("chats").document(chatId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "chatType" to ChatType.DIRECT.name,
                    "createdBy" to uid,
                    "groupName" to resolvedTitle,
                    "groupDescription" to "",
                    "groupPhotoUrl" to photoUrl,
                    "onlyAdminsCanMessage" to false,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "memberSummaries" to mapOf(
                        uid to mapOf(
                            "displayName" to currentProfile.displayName,
                            "username" to currentProfile.username,
                            "photoUrl" to currentProfile.photoUrl,
                            "onlineNow" to currentProfile.onlineNow
                        )
                    ),
                    "pinnedByUids" to emptyList<String>(),
                    "archivedByUids" to emptyList<String>(),
                    "mutedByUids" to emptyList<String>(),
                    "hiddenByUids" to emptyList<String>(),
                    "typingUids" to emptyList<String>(),
                    "unreadCounts" to mapOf(uid to 0L),
                    "lastMessageText" to "",
                    "lastMessageType" to MessageType.TEXT.name,
                    "lastMessageSenderId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "groupName" to resolvedTitle,
                        "groupPhotoUrl" to photoUrl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupChat(
        currentProfile: PublicProfile,
        groupName: String,
        groupDescription: String,
        groupPhotoUrl: String,
        members: List<PublicProfile>
    ): Result<String> {
        val uid = requireUid()
        val trimmedName = groupName.trim()
        val trimmedDescription = groupDescription.trim().take(300)
        if (trimmedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Grup adı boş olamaz."))
        }
        val allProfiles = (listOf(currentProfile) + members).distinctBy { it.uid }
        if (allProfiles.size < 2) {
            return Result.failure(IllegalArgumentException("Grup için en az 1 üye seçmelisiniz."))
        }
        val docRef = db.collection("chats").document()
        val memberUids = allProfiles.map { it.uid }
        val summaries = allProfiles.associate { profile ->
            profile.uid to mapOf(
                "displayName" to profile.displayName,
                "username" to profile.username,
                "photoUrl" to profile.photoUrl,
                "onlineNow" to profile.onlineNow
            )
        }
        val unread = memberUids.associateWith { 0L }

        return try {
            val payload = mapOf(
                "chatType" to ChatType.GROUP.name,
                "createdBy" to uid,
                "groupName" to trimmedName,
                "groupDescription" to trimmedDescription,
                "groupPhotoUrl" to groupPhotoUrl,
                "onlyAdminsCanMessage" to false,
                "memberUids" to memberUids,
                "adminUids" to listOf(uid),
                "memberSummaries" to summaries,
                "pinnedByUids" to emptyList<String>(),
                "archivedByUids" to emptyList<String>(),
                "mutedByUids" to emptyList<String>(),
                "hiddenByUids" to emptyList<String>(),
                "typingUids" to emptyList<String>(),
                "unreadCounts" to unread,
                "lastMessageText" to "Grup oluşturuldu",
                "lastMessageType" to MessageType.TEXT.name,
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chatRoom: ChatRoom,
        senderProfile: PublicProfile,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        mediaUrl: String? = null,
        mediaName: String? = null,
        mediaDurationSec: Long? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null,
        pollAllowMultiple: Boolean? = null,
        pollExpiresAt: Timestamp? = null,
        locationLat: Double? = null,
        locationLng: Double? = null,
        locationTitle: String? = null,
        locationAddress: String? = null,
        locationLive: Boolean? = null,
        locationActive: Boolean? = null,
        locationExpiresAt: Timestamp? = null,
        replyTo: ChatMessage? = null,
        forwardedFrom: String? = null,
        sharedStatus: StatusStory? = null
    ): Result<String> {
        val uid = requireUid()
        if (chatRoom.chatType == ChatType.GROUP.name &&
            chatRoom.onlyAdminsCanMessage &&
            uid !in chatRoom.adminUids
        ) {
            return Result.failure(IllegalStateException("Bu grupta yalnızca yöneticiler mesaj gönderebilir."))
        }
        if (messageType == MessageType.STATUS_SHARE &&
            sharedStatus?.allowShare == false &&
            sharedStatus.authorUid != uid
        ) {
            return Result.failure(IllegalStateException("Bu durumun sohbetlerde paylaşılması kapatılmış."))
        }
        val chatId = chatRoom.id
        val msgRef = db.collection("chats").document(chatId).collection("messages").document()
        val preview = when (messageType) {
            MessageType.TEXT -> text.trim()
            MessageType.IMAGE -> "📷 Fotoğraf"
            MessageType.VIDEO -> "🎥 Video"
            MessageType.AUDIO -> "🎤 Sesli mesaj"
            MessageType.FILE -> "📎 ${mediaName ?: "Dosya"}"
            MessageType.POLL -> "📊 Anket: ${pollQuestion ?: ""}"
            MessageType.LOCATION -> if (locationLive == true) "📍 Canlı konum" else "📍 ${locationTitle ?: "Konum"}"
            MessageType.GIF -> "🎞️ GIF"
            MessageType.STATUS_SHARE -> "📖 ${text.trim().ifBlank { "Durum paylaşıldı" }}"
            MessageType.STATUS_REPLY -> "💬 Duruma yanıt: ${text.trim()}"
        }.take(450)

        val statusPreviewText = sharedStatus?.let { st ->
            st.textContent.trim().ifBlank {
                st.overlays.firstOrNull { it.kind == "TEXT" && it.text.isNotBlank() }?.text?.trim()
                    ?: st.overlays.joinToString(" ") { it.text }.trim()
            }
        }?.take(1000)

        return try {
            val payload = mutableMapOf<String, Any?>(
                "chatId" to chatId,
                "senderId" to uid,
                "senderName" to senderProfile.displayName.ifBlank { senderProfile.username },
                "memberUids" to chatRoom.memberUids,
                "text" to text.trim(),
                "messageType" to messageType.name,
                "mediaUrl" to mediaUrl,
                "mediaName" to mediaName,
                "mediaDurationSec" to mediaDurationSec,
                "pollQuestion" to pollQuestion,
                "pollOptions" to pollOptions,
                "pollVotes" to if (messageType == MessageType.POLL) emptyMap<String, String>() else null,
                "pollAllowMultiple" to if (messageType == MessageType.POLL) (pollAllowMultiple ?: false) else null,
                "pollExpiresAt" to pollExpiresAt,
                "locationLat" to locationLat,
                "locationLng" to locationLng,
                "locationTitle" to locationTitle?.take(160),
                "locationAddress" to locationAddress?.take(300),
                "locationLive" to locationLive,
                "locationActive" to locationActive,
                "locationExpiresAt" to locationExpiresAt,
                "replyToMessageId" to replyTo?.id?.takeIf { it.isNotBlank() },
                "replyToText" to replyTo?.let { replyPreview(it) }?.take(250),
                "replyToSenderName" to replyTo?.senderName?.takeIf { it.isNotBlank() },
                "forwardedFrom" to forwardedFrom?.takeIf { it.isNotBlank() },
                "sharedStatusId" to sharedStatus?.id?.takeIf { it.isNotBlank() }?.take(128),
                "sharedStatusAuthorName" to sharedStatus?.authorDisplayName?.ifBlank { sharedStatus.authorUsername }?.take(60),
                "sharedStatusAuthorUsername" to sharedStatus?.authorUsername?.takeIf { it.isNotBlank() }?.take(30),
                "sharedStatusType" to sharedStatus?.statusType?.takeIf { it in listOf("TEXT", "IMAGE", "VIDEO") },
                "sharedStatusText" to statusPreviewText?.takeIf { it.isNotBlank() },
                "sharedStatusMediaUrl" to sharedStatus?.takeIf { it.statusType == StatusType.IMAGE.name }?.mediaUrl?.takeIf { it.isNotBlank() },
                "sharedStatusBgHex" to sharedStatus?.backgroundColorHex?.takeIf { it.isNotBlank() }?.take(16),
                "sharedStatusTextColorHex" to sharedStatus?.textColorHex?.takeIf { it.isNotBlank() }?.take(16),
                "sharedStatusPollQuestion" to sharedStatus?.pollQuestion?.takeIf { it.isNotBlank() }?.take(200),
                "sharedStatusMusicTitle" to sharedStatus?.musicTitle?.takeIf { it.isNotBlank() }?.take(160),
                "reactions" to emptyMap<String, String>(),
                "deliveredToUids" to listOf(uid),
                "deliveredAtBy" to emptyMap<String, Any>(),
                "readByUids" to listOf(uid),
                "readAtBy" to emptyMap<String, Any>(),
                "starredByUids" to emptyList<String>(),
                "deletedForUids" to emptyList<String>(),
                "deletedForEveryone" to false,
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val updatedUnread = chatRoom.unreadCounts.toMutableMap()
            chatRoom.memberUids.forEach { memberUid ->
                if (memberUid == uid) {
                    updatedUnread[memberUid] = 0L
                } else {
                    updatedUnread[memberUid] = (updatedUnread[memberUid] ?: 0L) + 1L
                }
            }

            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                db.collection("chats").document(chatId),
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageType" to messageType.name,
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to updatedUnread,
                    "hiddenByUids" to emptyList<String>(),
                    "typingUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendStatusReplyToAuthor(
        senderProfile: PublicProfile,
        story: StatusStory,
        replyText: String,
        authorProfile: PublicProfile? = null
    ): Result<String> {
        val cleanReply = replyText.trim()
        if (cleanReply.isEmpty()) {
            return Result.failure(IllegalArgumentException("Yanıt boş olamaz."))
        }
        val uid = requireUid()
        if (story.authorUid == uid) {
            return Result.failure(IllegalArgumentException("Kendi durumunuza sohbet yanıtı gönderilemez."))
        }
        val targetProfile = authorProfile ?: PublicProfile(
            uid = story.authorUid,
            username = story.authorUsername,
            usernameLower = story.authorUsername.lowercase(),
            displayName = story.authorDisplayName.ifBlank { story.authorUsername },
            photoUrl = story.authorPhotoUrl
        )
        val chatIdResult = getOrCreateDirectChat(senderProfile, targetProfile)
        val chatId = chatIdResult.getOrElse { return Result.failure(it) }
        return try {
            val roomSnap = db.collection("chats").document(chatId).get().await()
            val room = roomSnap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: ChatRoom(
                    id = chatId,
                    chatType = ChatType.DIRECT.name,
                    createdBy = uid,
                    memberUids = listOf(uid, story.authorUid).sorted(),
                    adminUids = listOf(uid, story.authorUid).sorted()
                )
            sendMessage(
                chatRoom = room,
                senderProfile = senderProfile,
                text = cleanReply,
                messageType = MessageType.STATUS_REPLY,
                sharedStatus = story
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun sendStatusShareToUser(
        senderProfile: PublicProfile,
        targetProfile: PublicProfile,
        story: StatusStory,
        note: String = ""
    ): Result<String> {
        val uid = requireUid()
        if (targetProfile.uid == uid) {
            return Result.failure(IllegalArgumentException("Kendinize sohbet paylaşımı gönderemezsiniz."))
        }
        val chatIdResult = getOrCreateDirectChat(senderProfile, targetProfile)
        val chatId = chatIdResult.getOrElse { return Result.failure(it) }
        return try {
            val roomSnap = db.collection("chats").document(chatId).get().await()
            val room = roomSnap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: ChatRoom(
                    id = chatId,
                    chatType = ChatType.DIRECT.name,
                    createdBy = uid,
                    memberUids = listOf(uid, targetProfile.uid).sorted(),
                    adminUids = listOf(uid, targetProfile.uid).sorted()
                )
            sendMessage(
                chatRoom = room,
                senderProfile = senderProfile,
                text = note.trim(),
                messageType = MessageType.STATUS_SHARE,
                sharedStatus = story
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats/$chatId")
            Result.failure(e)
        }
    }

    private fun replyPreview(msg: ChatMessage): String {
        if (msg.text.isNotBlank()) return msg.text
        return when (msg.messageType) {
            MessageType.IMAGE.name -> "📷 Fotoğraf"
            MessageType.VIDEO.name -> "🎥 Video"
            MessageType.AUDIO.name -> "🎤 Sesli mesaj"
            MessageType.FILE.name -> "📎 ${msg.mediaName.ifBlank { "Dosya" }}"
            MessageType.POLL.name -> "📊 ${msg.pollQuestion.ifBlank { "Anket" }}"
            MessageType.LOCATION.name -> "📍 ${msg.locationTitle.ifBlank { "Konum" }}"
            MessageType.GIF.name -> "🎞️ GIF"
            MessageType.STATUS_SHARE.name -> "📖 Paylaşılan durum"
            MessageType.STATUS_REPLY.name -> "💬 Durum yanıtı"
            else -> ""
        }
    }

    suspend fun editMessage(chatId: String, messageId: String, newText: String): Result<Unit> {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Mesaj boş olamaz."))
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUid()
            db.document(path).update(
                mapOf(
                    "text" to trimmed,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForEveryone(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUid()
            db.document(path).update(
                mapOf(
                    "text" to "Bu mesaj silindi",
                    "deletedForEveryone" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForMe(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUid()
            db.document(path).update(
                mapOf(
                    "deletedForUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessagesForMe(chatId: String, messageIds: List<String>): Result<Unit> {
        if (messageIds.isEmpty()) return Result.success(Unit)
        val path = "chats/$chatId/messages"
        return try {
            val uid = requireUid()
            messageIds.distinct().chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msgId ->
                    val ref = db.collection("chats").document(chatId).collection("messages").document(msgId)
                    batch.update(
                        ref,
                        mapOf(
                            "deletedForUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessagesForEveryone(chatId: String, messageIds: List<String>): Result<Unit> {
        if (messageIds.isEmpty()) return Result.success(Unit)
        val path = "chats/$chatId/messages"
        return try {
            requireUid()
            messageIds.distinct().chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msgId ->
                    val ref = db.collection("chats").document(chatId).collection("messages").document(msgId)
                    batch.update(
                        ref,
                        mapOf(
                            "text" to "Bu mesaj silindi",
                            "deletedForEveryone" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStarMessage(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUid()
            val alreadyStarred = uid in message.starredByUids
            db.document(path).update(
                mapOf(
                    "starredByUids" to if (alreadyStarred) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setMessagesStarred(chatId: String, messageIds: List<String>, starred: Boolean): Result<Unit> {
        if (messageIds.isEmpty()) return Result.success(Unit)
        val path = "chats/$chatId/messages"
        return try {
            val uid = requireUid()
            messageIds.distinct().chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msgId ->
                    val ref = db.collection("chats").document(chatId).collection("messages").document(msgId)
                    batch.update(
                        ref,
                        mapOf(
                            "starredByUids" to if (starred) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveLocation(
        chatId: String,
        messageId: String,
        latitude: Double,
        longitude: Double,
        address: String
    ): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUid()
            db.document(path).update(
                mapOf(
                    "locationLat" to latitude,
                    "locationLng" to longitude,
                    "locationAddress" to address.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun stopLiveLocation(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUid()
            db.document(path).update(
                mapOf(
                    "locationActive" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUid()
            val msgRef = db.document(path)
            db.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (!snap.exists()) return@runTransaction
                val rawMap = snap.get("reactions") as? Map<*, *>
                val updated = rawMap?.entries
                    ?.associate { (k, v) -> k.toString() to (v?.toString() ?: "") }
                    ?.toMutableMap()
                    ?: mutableMapOf()
                val currentList = updated[uid].orEmpty()
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .toMutableList()
                if (emoji in currentList) {
                    currentList.remove(emoji)
                } else if (currentList.size < 12) {
                    currentList.add(emoji)
                }
                if (currentList.isEmpty()) {
                    updated.remove(uid)
                } else {
                    updated[uid] = currentList.joinToString(",")
                }
                tx.update(
                    msgRef,
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUid()
            val expiresAtMs = message.pollExpiresAt?.toDate()?.time
            if (expiresAtMs != null && expiresAtMs <= System.currentTimeMillis()) {
                return Result.failure(IllegalStateException("Bu anketin süresi doldu."))
            }
            val votes = message.pollVotes.toMutableMap()
            val currentSelection = votes[uid].orEmpty()
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableSet()
            if (message.pollAllowMultiple) {
                if (optionIndex in currentSelection) {
                    currentSelection.remove(optionIndex)
                } else {
                    currentSelection.add(optionIndex)
                }
                if (currentSelection.isEmpty()) {
                    votes.remove(uid)
                } else {
                    votes[uid] = currentSelection.sorted().joinToString(",")
                }
            } else {
                if (currentSelection == setOf(optionIndex)) {
                    votes.remove(uid)
                } else {
                    votes[uid] = optionIndex.toString()
                }
            }
            db.document(path).update(
                mapOf(
                    "pollVotes" to votes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markChatRead(chatRoom: ChatRoom, messages: List<ChatMessage>, readReceiptsEnabled: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        val chatRef = db.collection("chats").document(chatRoom.id)
        try {
            val currentUnread = chatRoom.unreadCounts[uid] ?: 0L
            if (currentUnread > 0L) {
                val updated = chatRoom.unreadCounts.toMutableMap()
                updated[uid] = 0L
                chatRef.update(
                    mapOf(
                        "unreadCounts" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            messages.filter { it.senderId != uid }.takeLast(30).forEach { msg ->
                val needsDelivery = uid !in msg.deliveredToUids
                val needsRead = readReceiptsEnabled && uid !in msg.readByUids
                if (needsDelivery || needsRead) {
                    val updates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (needsDelivery) {
                        updates["deliveredToUids"] = FieldValue.arrayUnion(uid)
                        updates["deliveredAtBy.$uid"] = FieldValue.serverTimestamp()
                    }
                    if (needsRead) {
                        updates["readByUids"] = FieldValue.arrayUnion(uid)
                        updates["readAtBy.$uid"] = FieldValue.serverTimestamp()
                    }
                    chatRef.collection("messages").document(msg.id).update(updates).await()
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, chatRef.path)
        }
    }

    suspend fun setTyping(chatId: String, isTyping: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("chats").document(chatId).update(
                mapOf(
                    "typingUids" to if (isTyping) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun togglePinChat(chatRoom: ChatRoom): Result<Unit> =
        toggleListField(chatRoom.id, "pinnedByUids", requireUid() in chatRoom.pinnedByUids)

    suspend fun toggleArchiveChat(chatRoom: ChatRoom): Result<Unit> =
        toggleListField(chatRoom.id, "archivedByUids", requireUid() in chatRoom.archivedByUids)

    suspend fun toggleMuteChat(chatRoom: ChatRoom): Result<Unit> =
        toggleListField(chatRoom.id, "mutedByUids", requireUid() in chatRoom.mutedByUids)

    suspend fun hideChat(chatId: String): Result<Unit> =
        toggleListField(chatId, "hiddenByUids", false)

    suspend fun addGroupMember(chatRoom: ChatRoom, profile: PublicProfile): Result<Unit> {
        val path = "chats/${chatRoom.id}"
        return try {
            requireUid()
            val updatedSummaries = chatRoom.memberSummaries.toMutableMap()
            updatedSummaries[profile.uid] = mapOf(
                "displayName" to profile.displayName,
                "username" to profile.username,
                "photoUrl" to profile.photoUrl,
                "onlineNow" to profile.onlineNow
            )
            db.document(path).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(profile.uid),
                    "memberSummaries" to updatedSummaries,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeGroupMember(chatRoom: ChatRoom, targetUid: String): Result<Unit> {
        val path = "chats/${chatRoom.id}"
        return try {
            requireUid()
            val updatedSummaries = chatRoom.memberSummaries.toMutableMap().apply { remove(targetUid) }
            db.document(path).update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(targetUid),
                    "adminUids" to FieldValue.arrayRemove(targetUid),
                    "memberSummaries" to updatedSummaries,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupDetails(
        chatRoom: ChatRoom,
        groupName: String,
        groupDescription: String,
        groupPhotoUrl: String
    ): Result<Unit> {
        val path = "chats/${chatRoom.id}"
        val trimmedName = groupName.trim()
        if (trimmedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Grup adı boş olamaz."))
        }
        return try {
            val uid = requireUid()
            if (uid !in chatRoom.adminUids) {
                return Result.failure(IllegalStateException("Yalnızca grup yöneticileri grup bilgilerini düzenleyebilir."))
            }
            db.document(path).update(
                mapOf(
                    "groupName" to trimmedName.take(80),
                    "groupDescription" to groupDescription.trim().take(300),
                    "groupPhotoUrl" to groupPhotoUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setOnlyAdminsCanMessage(
        chatRoom: ChatRoom,
        onlyAdminsCanMessage: Boolean
    ): Result<Unit> {
        val path = "chats/${chatRoom.id}"
        return try {
            val uid = requireUid()
            if (uid !in chatRoom.adminUids) {
                return Result.failure(IllegalStateException("Yalnızca grup yöneticileri mesaj ayarını değiştirebilir."))
            }
            db.document(path).update(
                mapOf(
                    "onlyAdminsCanMessage" to onlyAdminsCanMessage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun transferGroupAdmin(
        chatRoom: ChatRoom,
        newAdminUid: String
    ): Result<Unit> {
        val path = "chats/${chatRoom.id}"
        return try {
            val uid = requireUid()
            if (uid !in chatRoom.adminUids) {
                return Result.failure(IllegalStateException("Yalnızca grup yöneticisi yöneticiliği devredebilir."))
            }
            if (newAdminUid !in chatRoom.memberUids) {
                return Result.failure(IllegalArgumentException("Seçilen kullanıcı grubun üyesi değil."))
            }
            if (newAdminUid == uid) {
                return Result.failure(IllegalArgumentException("Zaten bu grubun yöneticisisiniz."))
            }
            db.document(path).update(
                mapOf(
                    "adminUids" to listOf(newAdminUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun toggleListField(chatId: String, field: String, currentlyPresent: Boolean): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUid()
            db.document(path).update(
                mapOf(
                    field to if (currentlyPresent) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
