package com.example.features.calls

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.unwrapFirestoreMessage
import com.example.core.model.AudioRouteOption
import com.example.core.model.CallStatus
import com.example.core.model.ChatRoom
import com.example.core.model.GroupVoiceCall
import com.example.core.model.PublicProfile
import com.example.core.model.UserSettings
import com.example.core.util.ImaChatNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection

data class ActiveGroupCallState(
    val call: GroupVoiceCall? = null,
    val phase: CallPhase = CallPhase.IDLE,
    val statusText: String = "",
    val durationSec: Long = 0L,
    val isMuted: Boolean = false,
    val currentRoute: AudioRouteOption = AudioRouteOption.SPEAKER,
    val availableRoutes: List<AudioRouteOption> = listOf(AudioRouteOption.EARPIECE, AudioRouteOption.SPEAKER),
    val isMinimized: Boolean = false,
    val connectedPeerUids: Set<String> = emptySet(),
    val endReason: String? = null
)

class GroupCallsViewModel(
    appContext: Context,
    private val repository: GroupCallsRepository,
    val currentUserId: String
) : ViewModel() {

    private val context = appContext.applicationContext

    val groupCalls: StateFlow<List<GroupVoiceCall>> = repository.observeGroupCalls(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeGroupCall = MutableStateFlow(ActiveGroupCallState())
    val activeGroupCall: StateFlow<ActiveGroupCallState> = _activeGroupCall.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private var currentSettings: UserSettings = UserSettings(uid = currentUserId)
    private var blockedUids: Set<String> = emptySet()

    private var callDocJob: Job? = null
    private var peersJob: Job? = null
    private val candidateJobs = mutableMapOf<String, Job>()
    private var timerJob: Job? = null
    private var ringTimeoutJob: Job? = null
    private var autoCloseJob: Job? = null

    private val offerSentToPeers = mutableSetOf<String>()
    private val answerSentToPeers = mutableSetOf<String>()
    private val remoteAnswerAppliedForPeers = mutableSetOf<String>()
    private val processedCandidateIds = mutableSetOf<String>()
    private val ignoredIncomingIds = mutableSetOf<String>()

    private val engine = GroupWebRtcAudioEngine(
        context = context,
        onLocalIceCandidate = { remoteUid, candidate ->
            val callId = _activeGroupCall.value.call?.id ?: return@GroupWebRtcAudioEngine
            viewModelScope.launch {
                repository.addPeerIceCandidate(
                    callId = callId,
                    otherUid = remoteUid,
                    sdpMid = candidate.sdpMid,
                    sdpMLineIndex = candidate.sdpMLineIndex,
                    candidate = candidate.sdp
                )
            }
        },
        onPeerConnectionStateChanged = { remoteUid, iceState ->
            when (iceState) {
                PeerConnection.IceConnectionState.CONNECTED,
                PeerConnection.IceConnectionState.COMPLETED -> {
                    engine.stopRingFeedback()
                    ringTimeoutJob?.cancel()
                    _activeGroupCall.update { st ->
                        val nextConnected = st.connectedPeerUids + remoteUid
                        st.copy(
                            phase = CallPhase.CONNECTED,
                            statusText = "${nextConnected.size + 1} kişi konuşmada",
                            connectedPeerUids = nextConnected
                        )
                    }
                    startTimerIfNeeded()
                }
                PeerConnection.IceConnectionState.DISCONNECTED,
                PeerConnection.IceConnectionState.FAILED,
                PeerConnection.IceConnectionState.CLOSED -> {
                    _activeGroupCall.update { st ->
                        st.copy(connectedPeerUids = st.connectedPeerUids - remoteUid)
                    }
                }
                else -> {}
            }
        },
        onAvailableRoutesChanged = { routes, selected ->
            _activeGroupCall.update { it.copy(availableRoutes = routes, currentRoute = selected) }
        }
    )

    init {
        viewModelScope.launch {
            groupCalls.collect { list ->
                inspectIncomingGroupCalls(list)
            }
        }
    }

    fun syncUserContext(settings: UserSettings, blocked: Set<String>) {
        currentSettings = settings
        blockedUids = blocked
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun activeCallForGroup(chatId: String): GroupVoiceCall? {
        val nowMs = System.currentTimeMillis()
        return groupCalls.value.firstOrNull { call ->
            if (call.chatId != chatId) return@firstOrNull false
            if (call.status != CallStatus.RINGING.name && call.status != CallStatus.ACCEPTED.name) return@firstOrNull false
            val updatedMs = call.updatedAt?.toDate()?.time ?: call.createdAt?.toDate()?.time ?: nowMs
            (nowMs - updatedMs) < 3_600_000L
        }
    }

    private fun inspectIncomingGroupCalls(list: List<GroupVoiceCall>) {
        val nowMs = System.currentTimeMillis()
        val incoming = list.firstOrNull { call ->
            if (call.id.isBlank() || call.id in ignoredIncomingIds) return@firstOrNull false
            if (call.startedByUid == currentUserId) return@firstOrNull false
            if (call.status != CallStatus.RINGING.name) return@firstOrNull false
            if (currentUserId in call.joinedUids || currentUserId in call.declinedUids) return@firstOrNull false
            if (call.startedByUid in blockedUids) return@firstOrNull false
            val createdMs = call.createdAt?.toDate()?.time ?: nowMs
            (nowMs - createdMs) in -10_000L..65_000L
        } ?: return

        val cur = _activeGroupCall.value
        if (cur.phase != CallPhase.IDLE && cur.phase != CallPhase.ENDED) return
        if (!currentSettings.callNotifications) {
            ignoredIncomingIds.add(incoming.id)
            return
        }

        ignoredIncomingIds.add(incoming.id)
        autoCloseJob?.cancel()
        resetPeerTracking()

        _activeGroupCall.value = ActiveGroupCallState(
            call = incoming,
            phase = CallPhase.INCOMING_RINGING,
            statusText = "${incoming.startedByDisplayName.ifBlank { "Grup üyesi" }} arıyor...",
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = if (currentSettings.callSpeakerDefault) AudioRouteOption.SPEAKER else AudioRouteOption.EARPIECE,
            isMinimized = false
        )

        engine.startIncomingRingFeedback(
            playSound = currentSettings.soundEnabled,
            vibrate = currentSettings.callVibrate && currentSettings.vibrateEnabled
        )
        ImaChatNotificationHelper.showIncomingCallNotification(
            context = context,
            callId = "grp_${incoming.id}",
            callerName = incoming.groupName.ifBlank { "Grup Araması" },
            callerUsername = incoming.startedByUsername.ifBlank { "grup" },
            soundEnabled = currentSettings.soundEnabled,
            vibrateEnabled = currentSettings.callVibrate && currentSettings.vibrateEnabled,
            chatId = incoming.chatId,
            deduplicate = true
        )
        observeActiveGroupCall(incoming.id)
        startRingTimeout(incoming, isStarter = false)
    }

    fun startGroupCall(
        me: PublicProfile,
        chatRoom: ChatRoom,
        directoryProfiles: List<PublicProfile>,
        hasOtherActiveCall: Boolean = false
    ) {
        if (hasOtherActiveCall || (_activeGroupCall.value.phase != CallPhase.IDLE && _activeGroupCall.value.phase != CallPhase.ENDED)) {
            _feedback.value = "Zaten devam eden bir aramanız var."
            return
        }
        if (chatRoom.onlyAdminsCanCall && currentUserId !in chatRoom.adminUids) {
            _feedback.value = "Bu grupta yalnızca yöneticiler arama başlatabilir."
            return
        }
        // If there is already an active call in this group, join it directly!
        activeCallForGroup(chatRoom.id)?.let { existing ->
            joinGroupCall(existing)
            return
        }
        if (chatRoom.memberUids.size < 2) {
            _feedback.value = "Grup araması için grupta en az 2 üye olmalıdır."
            return
        }

        autoCloseJob?.cancel()
        resetPeerTracking()

        _activeGroupCall.value = ActiveGroupCallState(
            call = null,
            phase = CallPhase.OUTGOING_RINGING,
            statusText = "Tüm grup üyeleri aranıyor...",
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = AudioRouteOption.SPEAKER,
            isMinimized = false
        )

        viewModelScope.launch {
            val res = repository.createGroupCall(me, chatRoom, directoryProfiles)
            res.onSuccess { callId ->
                val placeholder = GroupVoiceCall(
                    id = callId,
                    chatId = chatRoom.id,
                    groupName = chatRoom.groupName.ifBlank { "Grup Sohbeti" },
                    groupPhotoUrl = chatRoom.groupPhotoUrl,
                    startedByUid = me.uid,
                    startedByUsername = me.username,
                    startedByDisplayName = me.displayName.ifBlank { me.username },
                    participantUids = chatRoom.memberUids.distinct(),
                    joinedUids = listOf(me.uid),
                    status = CallStatus.RINGING.name
                )
                ignoredIncomingIds.add(callId)
                _activeGroupCall.update { it.copy(call = placeholder, statusText = "Grup üyeleri çalıyor...") }
                try {
                    engine.prepareSession(
                        defaultSpeaker = true,
                        enableNoiseSuppression = currentSettings.callNoiseSuppression
                    )
                    engine.startOutgoingRingbackTone(playSound = currentSettings.soundEnabled)
                    observeActiveGroupCall(callId)
                    startRingTimeout(placeholder, isStarter = true)
                } catch (e: Exception) {
                    Log.e("GroupCallsVM", "Audio session error: ${e.message}", e)
                    repository.leaveOrEndGroupCall(placeholder, 0L)
                    finishUi("Ses motoru başlatılamadı")
                }
            }.onFailure { err ->
                finishUi(unwrapFirestoreMessage(err, "Grup araması başlatılamadı."))
            }
        }
    }

    fun joinGroupCall(call: GroupVoiceCall) {
        if (call.id.isBlank()) return
        ignoredIncomingIds.add(call.id)
        engine.stopRingFeedback()
        ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
        ringTimeoutJob?.cancel()
        autoCloseJob?.cancel()
        resetPeerTracking()

        _activeGroupCall.value = ActiveGroupCallState(
            call = call,
            phase = CallPhase.CONNECTING,
            statusText = "Gruba bağlanılıyor...",
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = if (currentSettings.callSpeakerDefault) AudioRouteOption.SPEAKER else AudioRouteOption.SPEAKER,
            isMinimized = false
        )

        try {
            engine.prepareSession(
                defaultSpeaker = currentSettings.callSpeakerDefault,
                enableNoiseSuppression = currentSettings.callNoiseSuppression
            )
            viewModelScope.launch {
                repository.joinGroupCall(call)
                    .onSuccess {
                        observeActiveGroupCall(call.id)
                        startTimerIfNeeded()
                    }
                    .onFailure {
                        finishUi("Grup aramasına katılınamadı")
                    }
            }
        } catch (e: Exception) {
            Log.e("GroupCallsVM", "Join failed: ${e.message}", e)
            finishUi("Ses bağlantısı kurulamadı")
        }
    }

    fun acceptIncomingGroupCall() {
        val call = _activeGroupCall.value.call ?: return
        joinGroupCall(call)
    }

    fun declineIncomingGroupCall() {
        val call = _activeGroupCall.value.call
        engine.release()
        cancelJobs()
        if (call != null) {
            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
            viewModelScope.launch { repository.declineGroupCall(call) }
        }
        finishUi("Grup araması reddedildi")
    }

    fun leaveOrEndGroupCall() {
        val st = _activeGroupCall.value
        val call = st.call
        val elapsed = st.durationSec
        engine.release()
        cancelJobs()
        if (call != null) {
            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
            viewModelScope.launch { repository.leaveOrEndGroupCall(call, elapsed) }
        }
        finishUi(
            if (elapsed > 0L) "Grup aramasından ayrıldınız • ${formatCallDuration(elapsed)}"
            else "Grup araması sonlandırıldı"
        )
    }

    fun toggleMute() {
        val next = !_activeGroupCall.value.isMuted
        engine.setMuted(next)
        _activeGroupCall.update { it.copy(isMuted = next) }
    }

    fun toggleSpeakerQuick() {
        val cur = _activeGroupCall.value
        val target = if (cur.currentRoute == AudioRouteOption.SPEAKER) {
            when {
                AudioRouteOption.BLUETOOTH in cur.availableRoutes -> AudioRouteOption.BLUETOOTH
                AudioRouteOption.WIRED_HEADSET in cur.availableRoutes -> AudioRouteOption.WIRED_HEADSET
                else -> AudioRouteOption.EARPIECE
            }
        } else {
            AudioRouteOption.SPEAKER
        }
        selectAudioRoute(target)
    }

    fun selectAudioRoute(route: AudioRouteOption) {
        engine.selectAudioRoute(route)
        _activeGroupCall.update { it.copy(currentRoute = route) }
    }

    fun setMinimized(minimized: Boolean) {
        _activeGroupCall.update { it.copy(isMinimized = minimized) }
    }

    private fun observeActiveGroupCall(callId: String) {
        callDocJob?.cancel()
        peersJob?.cancel()

        callDocJob = viewModelScope.launch {
            repository.observeGroupCallById(callId)
                .catch { emit(null) }
                .collect { updated ->
                    if (updated == null) return@collect
                    _activeGroupCall.update { it.copy(call = updated) }
                    val st = _activeGroupCall.value

                    when (updated.status) {
                        CallStatus.ENDED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${updated.id}")
                            val elapsed = maxOf(st.durationSec, updated.durationSec)
                            engine.release()
                            cancelJobs()
                            finishUi(if (elapsed > 0L) "Grup görüşmesi sona erdi • ${formatCallDuration(elapsed)}" else "Grup araması sona erdi")
                            return@collect
                        }
                        CallStatus.REJECTED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${updated.id}")
                            engine.release()
                            cancelJobs()
                            finishUi("Tüm üyeler aramayı reddetti")
                            return@collect
                        }
                        CallStatus.CANCELLED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${updated.id}")
                            engine.release()
                            cancelJobs()
                            finishUi("Grup araması iptal edildi")
                            return@collect
                        }
                        CallStatus.MISSED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${updated.id}")
                            engine.release()
                            cancelJobs()
                            finishUi("Cevap yok")
                            return@collect
                        }
                        CallStatus.ACCEPTED.name -> {
                            if (st.phase != CallPhase.INCOMING_RINGING) {
                                ringTimeoutJob?.cancel()
                                engine.stopRingFeedback()
                                if (updated.joinedUids.size >= 2) {
                                    _activeGroupCall.update {
                                        it.copy(
                                            phase = CallPhase.CONNECTED,
                                            statusText = "${updated.joinedUids.size} kişi görüşmede"
                                        )
                                    }
                                    startTimerIfNeeded()
                                }
                            }
                        }
                    }

                    // Manage WebRTC mesh connections when we are actively joined
                    if (st.phase != CallPhase.INCOMING_RINGING && currentUserId in updated.joinedUids) {
                        val activeRemotes = updated.joinedUids.filter { it != currentUserId }.toSet()
                        // Remove peers who left
                        offerSentToPeers.toList().filter { it !in activeRemotes }.forEach { leftUid ->
                            engine.removePeer(leftUid)
                            offerSentToPeers.remove(leftUid)
                            answerSentToPeers.remove(leftUid)
                            remoteAnswerAppliedForPeers.remove(leftUid)
                            candidateJobs.remove(leftUid)?.cancel()
                        }
                        // Deterministic glare-free mesh: lexicographically smaller UID sends offer
                        activeRemotes.forEach { remoteUid ->
                            observePeerCandidates(callId, remoteUid)
                            if (currentUserId < remoteUid && offerSentToPeers.add(remoteUid)) {
                                engine.createOfferForPeer(
                                    remoteUid = remoteUid,
                                    onOfferCreated = { offerSdp ->
                                        viewModelScope.launch {
                                            repository.writePeerOffer(callId, remoteUid, offerSdp)
                                        }
                                    },
                                    onError = { err ->
                                        Log.e("GroupCallsVM", "Offer error to $remoteUid: $err")
                                        offerSentToPeers.remove(remoteUid)
                                    }
                                )
                            }
                        }
                    }
                }
        }

        peersJob = viewModelScope.launch {
            repository.observePeerSignals(callId)
                .catch { emit(emptyList()) }
                .collect { signals ->
                    val st = _activeGroupCall.value
                    if (st.phase == CallPhase.INCOMING_RINGING) return@collect
                    signals.forEach { sig ->
                        if (currentUserId !in sig.participantUids) return@forEach
                        val otherUid = if (sig.offererUid == currentUserId) sig.answererUid else sig.offererUid
                        if (sig.answererUid == currentUserId && sig.offerSdp.isNotBlank() && answerSentToPeers.add(otherUid)) {
                            observePeerCandidates(callId, otherUid)
                            engine.handleOfferAndCreateAnswer(
                                remoteUid = otherUid,
                                offerSdp = sig.offerSdp,
                                onAnswerCreated = { answerSdp ->
                                    viewModelScope.launch {
                                        repository.writePeerAnswer(callId, sig.offererUid, answerSdp)
                                    }
                                },
                                onError = { err ->
                                    Log.e("GroupCallsVM", "Answer error to $otherUid: $err")
                                    answerSentToPeers.remove(otherUid)
                                }
                            )
                        } else if (sig.offererUid == currentUserId && sig.answerSdp.isNotBlank() && remoteAnswerAppliedForPeers.add(otherUid)) {
                            engine.setRemoteAnswer(otherUid, sig.answerSdp)
                        }
                    }
                }
        }
    }

    private fun observePeerCandidates(callId: String, remoteUid: String) {
        if (candidateJobs.containsKey(remoteUid)) return
        val pId = repository.pairId(currentUserId, remoteUid)
        candidateJobs[remoteUid] = viewModelScope.launch {
            repository.observePeerCandidates(callId, pId)
                .catch { emit(emptyList()) }
                .collect { list ->
                    list.forEach { cand ->
                        if (cand.senderUid == currentUserId) return@forEach
                        val dedupKey = "${pId}_${cand.id.ifBlank { "${cand.sdpMid}_${cand.sdpMLineIndex}_${cand.candidate}" }}"
                        if (processedCandidateIds.add(dedupKey)) {
                            engine.addRemoteIceCandidate(
                                remoteUid,
                                IceCandidate(cand.sdpMid, cand.sdpMLineIndex, cand.candidate)
                            )
                        }
                    }
                }
        }
    }

    private fun startRingTimeout(call: GroupVoiceCall, isStarter: Boolean) {
        ringTimeoutJob?.cancel()
        ringTimeoutJob = viewModelScope.launch {
            delay(50_000L)
            val st = _activeGroupCall.value
            val currentJoinedSize = st.call?.joinedUids?.size ?: 0
            if (st.phase == CallPhase.OUTGOING_RINGING && currentJoinedSize <= 1) {
                ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
                engine.release()
                cancelJobs()
                if (isStarter) {
                    repository.markGroupCallMissed(call)
                }
                finishUi("Kimse yanıt vermedi")
            } else if (st.phase == CallPhase.INCOMING_RINGING) {
                ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
                engine.release()
                cancelJobs()
                finishUi("Cevapsız grup araması")
            }
        }
    }

    private fun startTimerIfNeeded() {
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _activeGroupCall.update { st ->
                    if (st.phase == CallPhase.CONNECTED || st.phase == CallPhase.CONNECTING) {
                        st.copy(durationSec = st.durationSec + 1L)
                    } else st
                }
            }
        }
    }

    private fun finishUi(message: String) {
        _activeGroupCall.update {
            it.copy(
                phase = CallPhase.ENDED,
                statusText = message,
                endReason = message,
                isMinimized = false
            )
        }
        autoCloseJob?.cancel()
        autoCloseJob = viewModelScope.launch {
            delay(1800L)
            if (_activeGroupCall.value.phase == CallPhase.ENDED) {
                _activeGroupCall.value = ActiveGroupCallState()
                resetPeerTracking()
            }
        }
    }

    private fun resetPeerTracking() {
        offerSentToPeers.clear()
        answerSentToPeers.clear()
        remoteAnswerAppliedForPeers.clear()
        processedCandidateIds.clear()
        candidateJobs.values.forEach { it.cancel() }
        candidateJobs.clear()
    }

    private fun cancelJobs() {
        callDocJob?.cancel()
        peersJob?.cancel()
        timerJob?.cancel()
        ringTimeoutJob?.cancel()
        candidateJobs.values.forEach { it.cancel() }
        candidateJobs.clear()
        callDocJob = null
        peersJob = null
        timerJob = null
        ringTimeoutJob = null
    }

    override fun onCleared() {
        cancelJobs()
        autoCloseJob?.cancel()
        engine.release()
        super.onCleared()
    }
}
