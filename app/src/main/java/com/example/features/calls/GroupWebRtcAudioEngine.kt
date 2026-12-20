package com.example.features.calls

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.core.model.AudioRouteOption
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule

class GroupWebRtcAudioEngine(
    context: Context,
    private val onLocalIceCandidate: (remoteUid: String, candidate: IceCandidate) -> Unit,
    private val onPeerConnectionStateChanged: (remoteUid: String, state: PeerConnection.IceConnectionState) -> Unit,
    private val onAvailableRoutesChanged: (List<AudioRouteOption>, AudioRouteOption) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var factory: PeerConnectionFactory? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private val peers = mutableMapOf<String, PeerConnection>()
    private val remoteDescSet = mutableSetOf<String>()
    private val pendingCandidates = mutableMapOf<String, MutableList<IceCandidate>>()

    private var audioFocusRequest: AudioFocusRequest? = null
    private var savedAudioMode: Int = AudioManager.MODE_NORMAL
    private var savedSpeakerOn: Boolean = false
    private var savedMicMuted: Boolean = false
    private var audioModeActive: Boolean = false

    private var ringtone: Ringtone? = null
    private var ringbackTone: ToneGenerator? = null
    private var currentRoute: AudioRouteOption = AudioRouteOption.SPEAKER
    private var isMuted: Boolean = false

    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun3.l.google.com:19302").createIceServer()
    )

    companion object {
        private const val TAG = "GroupWebRtcAudioEngine"
        @Volatile
        private var isFactoryInitialized = false

        @Synchronized
        private fun ensureFactoryInitialized(context: Context) {
            if (!isFactoryInitialized) {
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                        .setEnableInternalTracer(false)
                        .createInitializationOptions()
                )
                isFactoryInitialized = true
            }
        }
    }

    fun startIncomingRingFeedback(playSound: Boolean, vibrate: Boolean) {
        stopRingFeedback()
        if (playSound) {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ringtone = RingtoneManager.getRingtone(appContext, uri)?.apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) isLooping = true
                    play()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Ringtone unavailable: ${e.message}")
            }
        }
        if (vibrate) {
            try {
                val pattern = longArrayOf(0L, 600L, 900L, 600L, 900L)
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Vibrator unavailable: ${e.message}")
            }
        }
    }

    fun startOutgoingRingbackTone(playSound: Boolean) {
        stopRingFeedback()
        if (!playSound) return
        try {
            ringbackTone = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 50).apply {
                startTone(ToneGenerator.TONE_SUP_RINGTONE)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Ringback tone unavailable: ${e.message}")
        }
    }

    fun stopRingFeedback() {
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        }
        ringtone = null
        try {
            ringbackTone?.stopTone()
            ringbackTone?.release()
        } catch (_: Exception) {
        }
        ringbackTone = null
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    fun prepareSession(defaultSpeaker: Boolean, enableNoiseSuppression: Boolean) {
        if (!audioModeActive) {
            savedAudioMode = audioManager.mode
            @Suppress("DEPRECATION")
            savedSpeakerOn = audioManager.isSpeakerphoneOn
            savedMicMuted = audioManager.isMicrophoneMute
            audioModeActive = true
        }
        requestCallAudioFocus()
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isMicrophoneMute = false

        val routes = queryAvailableAudioRoutes()
        val initialRoute = when {
            AudioRouteOption.BLUETOOTH in routes -> AudioRouteOption.BLUETOOTH
            AudioRouteOption.WIRED_HEADSET in routes -> AudioRouteOption.WIRED_HEADSET
            defaultSpeaker && AudioRouteOption.SPEAKER in routes -> AudioRouteOption.SPEAKER
            AudioRouteOption.SPEAKER in routes -> AudioRouteOption.SPEAKER
            else -> routes.firstOrNull() ?: AudioRouteOption.EARPIECE
        }
        selectAudioRoute(initialRoute)

        if (factory == null) {
            ensureFactoryInitialized(appContext)
            val adm = JavaAudioDeviceModule.builder(appContext)
                .setUseHardwareAcousticEchoCanceler(true)
                .setUseHardwareNoiseSuppressor(enableNoiseSuppression)
                .createAudioDeviceModule()
            val createdFactory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .createPeerConnectionFactory()
            adm.release()
            factory = createdFactory

            val audioConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", enableNoiseSuppression.toString()))
            }
            val source = createdFactory.createAudioSource(audioConstraints)
            val track = createdFactory.createAudioTrack("IMACHAT_GRP_AUDIO", source).apply {
                setEnabled(!isMuted)
            }
            audioSource = source
            localAudioTrack = track
        }
    }

    fun hasPeer(remoteUid: String): Boolean = peers.containsKey(remoteUid)

    private fun createOrGetPeer(remoteUid: String): PeerConnection? {
        peers[remoteUid]?.let { return it }
        val f = factory ?: return null
        val track = localAudioTrack ?: return null

        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val pc = f.createPeerConnection(
            rtcConfig,
            object : PeerConnection.Observer {
                override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                    if (state != null) onPeerConnectionStateChanged(remoteUid, state)
                }
                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (candidate != null) onLocalIceCandidate(remoteUid, candidate)
                }
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {}
                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(channel: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                    receiver?.track()?.setEnabled(true)
                }
            }
        ) ?: return null

        pc.addTrack(track, listOf("IMACHAT_GRP_STREAM"))
        peers[remoteUid] = pc
        return pc
    }

    fun createOfferForPeer(
        remoteUid: String,
        onOfferCreated: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val pc = createOrGetPeer(remoteUid) ?: return onError("Peer bağlantısı oluşturulamadı.")
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) return onError("Offer boş.")
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() = onOfferCreated(desc.description)
                    override fun onSetFailure(error: String?) = onError(error.orEmpty())
                }, desc)
            }
            override fun onCreateFailure(error: String?) = onError(error.orEmpty())
        }, constraints)
    }

    fun handleOfferAndCreateAnswer(
        remoteUid: String,
        offerSdp: String,
        onAnswerCreated: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        val pc = createOrGetPeer(remoteUid) ?: return onError("Peer bağlantısı oluşturulamadı.")
        val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet.add(remoteUid)
                flushPendingCandidates(remoteUid)
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
                }
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(answerDesc: SessionDescription?) {
                        if (answerDesc == null) return onError("Answer boş.")
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() = onAnswerCreated(answerDesc.description)
                            override fun onSetFailure(error: String?) = onError(error.orEmpty())
                        }, answerDesc)
                    }
                    override fun onCreateFailure(error: String?) = onError(error.orEmpty())
                }, constraints)
            }
            override fun onSetFailure(error: String?) = onError(error.orEmpty())
        }, remoteDesc)
    }

    fun setRemoteAnswer(remoteUid: String, answerSdp: String) {
        val pc = peers[remoteUid] ?: return
        val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescSet.add(remoteUid)
                flushPendingCandidates(remoteUid)
            }
        }, remoteDesc)
    }

    fun addRemoteIceCandidate(remoteUid: String, candidate: IceCandidate) {
        val pc = peers[remoteUid]
        if (pc == null || remoteUid !in remoteDescSet) {
            pendingCandidates.getOrPut(remoteUid) { mutableListOf() }.add(candidate)
            return
        }
        try {
            pc.addIceCandidate(candidate)
        } catch (e: Exception) {
            Log.w(TAG, "addIceCandidate failed for $remoteUid: ${e.message}")
        }
    }

    private fun flushPendingCandidates(remoteUid: String) {
        val pc = peers[remoteUid] ?: return
        val queued = pendingCandidates.remove(remoteUid) ?: return
        queued.forEach { cand ->
            try {
                pc.addIceCandidate(cand)
            } catch (_: Exception) {
            }
        }
    }

    fun removePeer(remoteUid: String) {
        remoteDescSet.remove(remoteUid)
        pendingCandidates.remove(remoteUid)
        peers.remove(remoteUid)?.let { pc ->
            try {
                pc.close()
                pc.dispose()
            } catch (_: Exception) {
            }
        }
    }

    fun queryAvailableAudioRoutes(): List<AudioRouteOption> {
        val routes = mutableListOf<AudioRouteOption>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val devices = try {
                audioManager.availableCommunicationDevices
            } catch (_: Exception) {
                emptyList()
            }
            if (devices.any { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }) routes.add(AudioRouteOption.EARPIECE)
            if (devices.any { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }) routes.add(AudioRouteOption.SPEAKER)
            if (devices.any {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                }
            ) routes.add(AudioRouteOption.WIRED_HEADSET)
            if (devices.any {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
            ) routes.add(AudioRouteOption.BLUETOOTH)
        } else {
            routes.add(AudioRouteOption.EARPIECE)
            routes.add(AudioRouteOption.SPEAKER)
            @Suppress("DEPRECATION")
            if (audioManager.isWiredHeadsetOn) routes.add(AudioRouteOption.WIRED_HEADSET)
            @Suppress("DEPRECATION")
            if (audioManager.isBluetoothScoAvailableOffCall || audioManager.isBluetoothA2dpOn) routes.add(AudioRouteOption.BLUETOOTH)
        }
        if (routes.isEmpty()) {
            routes.add(AudioRouteOption.EARPIECE)
            routes.add(AudioRouteOption.SPEAKER)
        }
        return routes.distinct()
    }

    fun selectAudioRoute(route: AudioRouteOption) {
        currentRoute = route
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = audioManager.availableCommunicationDevices
                val targetDevice = when (route) {
                    AudioRouteOption.EARPIECE -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                    AudioRouteOption.SPEAKER -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    AudioRouteOption.WIRED_HEADSET -> devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                    }
                    AudioRouteOption.BLUETOOTH -> devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                    }
                }
                if (targetDevice != null) {
                    audioManager.setCommunicationDevice(targetDevice)
                }
            } else {
                @Suppress("DEPRECATION")
                when (route) {
                    AudioRouteOption.SPEAKER -> {
                        if (audioManager.isBluetoothScoOn) audioManager.stopBluetoothSco()
                        audioManager.isBluetoothScoOn = false
                        audioManager.isSpeakerphoneOn = true
                    }
                    AudioRouteOption.EARPIECE, AudioRouteOption.WIRED_HEADSET -> {
                        if (audioManager.isBluetoothScoOn) audioManager.stopBluetoothSco()
                        audioManager.isBluetoothScoOn = false
                        audioManager.isSpeakerphoneOn = false
                    }
                    AudioRouteOption.BLUETOOTH -> {
                        audioManager.isSpeakerphoneOn = false
                        audioManager.startBluetoothSco()
                        audioManager.isBluetoothScoOn = true
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio route switch failed ($route): ${e.message}")
        }
        onAvailableRoutesChanged(queryAvailableAudioRoutes(), currentRoute)
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        try {
            localAudioTrack?.setEnabled(!muted)
            audioManager.isMicrophoneMute = muted
        } catch (e: Exception) {
            Log.w(TAG, "Mute toggle failed: ${e.message}")
        }
    }

    private fun requestCallAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .build()
            audioFocusRequest = req
            runCatching { audioManager.requestAudioFocus(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                audioManager.requestAudioFocus(null, AudioManager.STREAM_VOICE_CALL, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        }
    }

    private fun restoreAudioSession() {
        if (!audioModeActive) return
        audioModeActive = false
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                if (audioManager.isBluetoothScoOn) audioManager.stopBluetoothSco()
                @Suppress("DEPRECATION")
                audioManager.isBluetoothScoOn = false
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = savedSpeakerOn
            }
            audioManager.isMicrophoneMute = savedMicMuted
            audioManager.mode = savedAudioMode
        } catch (_: Exception) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(null) }
        }
    }

    fun release() {
        stopRingFeedback()
        remoteDescSet.clear()
        pendingCandidates.clear()
        peers.values.toList().forEach { pc ->
            try {
                pc.close()
                pc.dispose()
            } catch (_: Exception) {
            }
        }
        peers.clear()
        try {
            localAudioTrack?.setEnabled(false)
            localAudioTrack?.dispose()
        } catch (_: Exception) {
        }
        localAudioTrack = null
        try {
            audioSource?.dispose()
        } catch (_: Exception) {
        }
        audioSource = null
        try {
            factory?.dispose()
        } catch (_: Exception) {
        }
        factory = null
        restoreAudioSession()
        isMuted = false
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }
}
