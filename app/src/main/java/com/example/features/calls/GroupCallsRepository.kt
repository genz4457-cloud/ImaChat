package com.example.features.calls

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.model.CallIceCandidate
import com.example.core.model.CallStatus
import com.example.core.model.ChatRoom
import com.example.core.model.GroupCallPeerSignal
import com.example.core.model.GroupVoiceCall
import com.example.core.model.MessageType
import com.example.core.model.NotificationType
import com.example.core.model.PublicProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GroupCallsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Oturum açık değil.")

    fun pairId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "${sorted[0]}_${sorted[1]}"
    }

    private fun groupCallChatText(status: CallStatus, durationSec: Long, joinedCount: Int): String = when (status) {
        CallStatus.RINGING -> "Grup sesli araması başlatıldı..."
        CallStatus.ACCEPTED -> "Grup sesli araması • $joinedCount kişi katılıyor"
        CallStatus.ENDED -> if (durationSec > 0L) "Grup sesli görüşmesi • ${formatCallDuration(durationSec)}" else "Grup sesli araması sona erdi"
        CallStatus.MISSED -> "Cevapsız grup araması"
        CallStatus.REJECTED -> "Reddedilen grup araması"
        CallStatus.CANCELLED -> "İptal edilen grup araması"
        CallStatus.BUSY -> "Grup araması meşgul"
    }

    fun observeGroupCalls(uid: String): Flow<List<GroupVoiceCall>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("group_calls")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GroupVoiceCall::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeGroupCallById(callId: String): Flow<GroupVoiceCall?> {
        if (callId.isBlank()) return flowOf(null)
        return db.collection("group_calls").document(callId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(GroupVoiceCall::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    fun observePeerSignals(callId: String): Flow<List<GroupCallPeerSignal>> {
        if (callId.isBlank()) return flowOf(emptyList())
        return db.collection("group_calls").document(callId)
            .collection("peers")
            .snapshots()
            .map { snap ->
                snap.toObjects(GroupCallPeerSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    fun observePeerCandidates(callId: String, pairId: String): Flow<List<CallIceCandidate>> {
        if (callId.isBlank() || pairId.isBlank()) return flowOf(emptyList())
        return db.collection("group_calls").document(callId)
            .collection("peers").document(pairId)
            .collection("candidates")
            .snapshots()
            .map { snap ->
                snap.toObjects(CallIceCandidate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    suspend fun createGroupCall(
        me: PublicProfile,
        chatRoom: ChatRoom,
        directoryProfiles: List<PublicProfile>
    ): Result<String> {
        val uid = requireUid()
        if (chatRoom.onlyAdminsCanCall && uid !in chatRoom.adminUids) {
            return Result.failure(IllegalStateException("Bu grupta yalnızca yöneticiler arama başlatabilir."))
        }
        val activeMembers = chatRoom.memberUids.distinct()
        if (activeMembers.size < 2) {
            return Result.failure(IllegalStateException("Grup araması için en az 2 üye gerekir."))
        }

        val docRef = db.collection("group_calls").document()
        return try {
            val profileByUid = directoryProfiles.associateBy { it.uid }
            val summaries = activeMembers.associateWith { memberUid ->
                val p = profileByUid[memberUid] ?: if (memberUid == uid) me else null
                val fallback = chatRoom.memberSummaries[memberUid]
                mapOf<String, Any?>(
                    "displayName" to (p?.displayName?.ifBlank { p.username }
                        ?: (fallback?.get("displayName") as? String)
                        ?: "Üye").take(60),
                    "username" to (p?.username
                        ?: (fallback?.get("username") as? String)
                        ?: "").take(30),
                    "photoUrl" to (p?.photoUrl
                        ?: (fallback?.get("photoUrl") as? String)
                        ?: "").takeIf { it.length <= 350000 }.orEmpty()
                )
            }

            val callerDisplay = me.displayName.ifBlank { me.username }.ifBlank { "Kullanıcı" }.take(60)
            val payload = hashMapOf<String, Any?>(
                "chatId" to chatRoom.id,
                "groupName" to chatRoom.groupName.ifBlank { "Grup Sohbeti" }.take(80),
                "groupPhotoUrl" to chatRoom.groupPhotoUrl.takeIf { it.length <= 350000 }.orEmpty(),
                "startedByUid" to uid,
                "startedByUsername" to me.username.take(30),
                "startedByDisplayName" to callerDisplay,
                "participantUids" to activeMembers,
                "joinedUids" to listOf(uid),
                "declinedUids" to emptyList<String>(),
                "memberSummaries" to summaries,
                "status" to CallStatus.RINGING.name,
                "durationSec" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            logGroupCallInChatAndNotifications(docRef.id, me.copy(uid = uid), chatRoom, activeMembers)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun logGroupCallInChatAndNotifications(
        callId: String,
        starter: PublicProfile,
        chatRoom: ChatRoom,
        memberUids: List<String>
    ) {
        val uid = starter.uid
        val starterDisplay = starter.displayName.ifBlank { starter.username }.ifBlank { "Kullanıcı" }.take(60)
        val groupLabel = chatRoom.groupName.ifBlank { "Grup Sohbeti" }.take(80)
        val summary = groupCallChatText(CallStatus.RINGING, 0L, 1)
        val preview = "📞 $summary"

        runCatching {
            val chatRef = db.collection("chats").document(chatRoom.id)
            val snap = chatRef.get().await()
            if (snap.exists()) {
                val rawUnread = (snap.get("unreadCounts") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedUnread = rawUnread.entries
                    .mapNotNull { (k, v) -> (k as? String)?.let { key -> key to ((v as? Number)?.toLong() ?: 0L) } }
                    .toMap()
                    .toMutableMap()
                memberUids.forEach { memberUid ->
                    updatedUnread[memberUid] = if (memberUid == uid) 0L else (updatedUnread[memberUid] ?: 0L) + 1L
                }
                chatRef.update(
                    mapOf(
                        "lastMessageText" to preview,
                        "perUserLastMessageText" to emptyMap<String, String>(),
                        "lastMessageType" to MessageType.CALL.name,
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "unreadCounts" to updatedUnread,
                        "hiddenByUids" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            chatRef.collection("messages").document("grpcall_$callId").set(
                mapOf(
                    "chatId" to chatRoom.id,
                    "senderId" to uid,
                    "senderName" to starterDisplay,
                    "memberUids" to memberUids,
                    "text" to summary,
                    "messageType" to MessageType.CALL.name,
                    "mediaName" to CallStatus.RINGING.name,
                    "mediaDurationSec" to 0L,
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
                )
            ).await()
        }

        // Notify every other group member in the Notifications tab
        memberUids.filter { it != uid }.forEach { memberUid ->
            runCatching {
                db.collection("notifications").document("grpcall_${callId}_$memberUid").set(
                    mapOf(
                        "recipientUid" to memberUid,
                        "actorUid" to uid,
                        "actorUsername" to starter.username.take(60),
                        "actorDisplayName" to starterDisplay,
                        "actorPhotoUrl" to starter.photoUrl.takeIf { it.length <= 350000 }.orEmpty(),
                        "type" to NotificationType.VOICE_CALL.name,
                        "title" to groupLabel.take(120),
                        "body" to "📞 $starterDisplay grup sesli araması başlattı",
                        "targetId" to callId.take(128),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun joinGroupCall(call: GroupVoiceCall): Result<Unit> {
        val uid = requireUid()
        val path = "group_calls/${call.id}"
        return try {
            val nextJoined = (call.joinedUids + uid).distinct()
            val nextDeclined = call.declinedUids - uid
            val nextStatus = if (nextJoined.size >= 2) CallStatus.ACCEPTED.name else CallStatus.RINGING.name
            db.document(path).update(
                mapOf(
                    "joinedUids" to nextJoined,
                    "declinedUids" to nextDeclined,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncGroupCallStatusToChat(
                callId = call.id,
                chatId = call.chatId,
                status = if (nextStatus == CallStatus.ACCEPTED.name) CallStatus.ACCEPTED else CallStatus.RINGING,
                durationSec = 0L,
                joinedCount = nextJoined.size
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineGroupCall(call: GroupVoiceCall): Result<Unit> {
        val uid = requireUid()
        val path = "group_calls/${call.id}"
        return try {
            val nextDeclined = (call.declinedUids + uid).distinct()
            val nextJoined = call.joinedUids - uid
            val others = call.participantUids.filter { it != call.startedByUid }
            val allOthersDeclined = others.isNotEmpty() && others.all { it in nextDeclined }
            val shouldReject = allOthersDeclined && call.status == CallStatus.RINGING.name

            val updates = mutableMapOf<String, Any>(
                "declinedUids" to nextDeclined,
                "joinedUids" to nextJoined,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (shouldReject) {
                updates["status"] = CallStatus.REJECTED.name
                updates["endedAt"] = FieldValue.serverTimestamp()
                updates["durationSec"] = 0L
            }
            db.document(path).update(updates).await()
            if (shouldReject) {
                syncGroupCallStatusToChat(call.id, call.chatId, CallStatus.REJECTED, 0L, 0)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveOrEndGroupCall(
        call: GroupVoiceCall,
        durationSec: Long
    ): Result<Unit> {
        val uid = requireUid()
        val path = "group_calls/${call.id}"
        return try {
            val freshSnap = db.document(path).get().await()
            val currentJoined = ((freshSnap.get("joinedUids") as? List<*>)
                ?.filterIsInstance<String>()
                ?: call.joinedUids) - uid
            val currentStatus = freshSnap.getString("status") ?: call.status
            val safeDuration = durationSec.coerceIn(0L, 86400L)

            val updates = mutableMapOf<String, Any>(
                "joinedUids" to currentJoined,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val finalStatus: CallStatus? = when {
                currentJoined.isEmpty() && currentStatus == CallStatus.RINGING.name -> CallStatus.CANCELLED
                currentJoined.isEmpty() -> CallStatus.ENDED
                else -> null
            }
            if (finalStatus != null) {
                updates["status"] = finalStatus.name
                updates["endedAt"] = FieldValue.serverTimestamp()
                updates["durationSec"] = safeDuration
            }
            db.document(path).update(updates).await()
            if (finalStatus != null) {
                syncGroupCallStatusToChat(call.id, call.chatId, finalStatus, safeDuration, 0)
            } else if (currentStatus == CallStatus.ACCEPTED.name) {
                syncGroupCallStatusToChat(call.id, call.chatId, CallStatus.ACCEPTED, 0L, currentJoined.size)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markGroupCallMissed(call: GroupVoiceCall): Result<Unit> {
        val path = "group_calls/${call.id}"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to CallStatus.MISSED.name,
                    "joinedUids" to emptyList<String>(),
                    "durationSec" to 0L,
                    "endedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncGroupCallStatusToChat(call.id, call.chatId, CallStatus.MISSED, 0L, 0)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncGroupCallStatusToChat(
        callId: String,
        chatId: String,
        status: CallStatus,
        durationSec: Long,
        joinedCount: Int
    ) {
        val summary = groupCallChatText(status, durationSec, joinedCount)
        runCatching {
            db.collection("chats").document(chatId)
                .collection("messages").document("grpcall_$callId")
                .update(
                    mapOf(
                        "text" to summary,
                        "mediaName" to status.name,
                        "mediaDurationSec" to durationSec.coerceIn(0L, 3600L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
        runCatching {
            val chatRef = db.collection("chats").document(chatId)
            val snap = chatRef.get().await()
            if (snap.exists() && snap.getString("lastMessageType") == MessageType.CALL.name) {
                chatRef.update(
                    mapOf(
                        "lastMessageText" to "📞 $summary",
                        "perUserLastMessageText" to emptyMap<String, String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun writePeerOffer(callId: String, otherUid: String, offerSdp: String) {
        val uid = requireUid()
        val pId = pairId(uid, otherUid)
        runCatching {
            db.collection("group_calls").document(callId)
                .collection("peers").document(pId)
                .set(
                    mapOf(
                        "offererUid" to uid,
                        "answererUid" to otherUid,
                        "participantUids" to listOf(uid, otherUid).sorted(),
                        "offerSdp" to offerSdp.take(59000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
        }
    }

    suspend fun writePeerAnswer(callId: String, offererUid: String, answerSdp: String) {
        val uid = requireUid()
        val pId = pairId(uid, offererUid)
        runCatching {
            db.collection("group_calls").document(callId)
                .collection("peers").document(pId)
                .set(
                    mapOf(
                        "offererUid" to offererUid,
                        "answererUid" to uid,
                        "participantUids" to listOf(uid, offererUid).sorted(),
                        "answerSdp" to answerSdp.take(59000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
        }
    }

    suspend fun addPeerIceCandidate(
        callId: String,
        otherUid: String,
        sdpMid: String?,
        sdpMLineIndex: Int,
        candidate: String
    ) {
        val uid = requireUid()
        val pId = pairId(uid, otherUid)
        runCatching {
            db.collection("group_calls").document(callId)
                .collection("peers").document(pId)
                .collection("candidates")
                .add(
                    mapOf(
                        "senderUid" to uid,
                        "sdpMid" to sdpMid.orEmpty().take(128),
                        "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 16),
                        "candidate" to candidate.take(4096),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }
}
