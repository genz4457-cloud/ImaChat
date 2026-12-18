package com.example.core.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.core.firebase.FirestoreProvider
import com.example.core.model.BlockedUser
import com.example.core.model.ChatRoom
import com.example.core.model.NotificationItem
import com.example.core.model.NotificationType
import com.example.core.model.PublicProfile
import com.example.core.model.SystemNotificationBroadcast
import com.example.core.model.UserSettings
import com.example.core.util.ImaChatNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ImaChatMessageSyncService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val auth: FirebaseAuth by lazy { Firebase.auth }
    private val registrations = mutableListOf<ListenerRegistration>()

    @Volatile
    private var attachedUid: String? = null

    @Volatile
    private var sessionStartMs: Long = System.currentTimeMillis()

    @Volatile
    private var latestRooms: List<ChatRoom> = emptyList()

    @Volatile
    private var latestNotifications: List<NotificationItem> = emptyList()

    @Volatile
    private var latestBroadcasts: List<SystemNotificationBroadcast> = emptyList()

    @Volatile
    private var latestDirectory: List<PublicProfile> = emptyList()

    @Volatile
    private var latestBlockedUids: Set<String> = emptySet()

    @Volatile
    private var latestSettings: UserSettings = UserSettings()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val uid = firebaseAuth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            detachListeners()
            stopSelf()
        } else if (uid != attachedUid) {
            promoteToForeground(resolveAccountLabel())
            attachListenersForUid(uid)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ImaChatNotificationHelper.recordInstallTimeIfNeeded(applicationContext)
        ImaChatNotificationHelper.ensureChannel(applicationContext)
        promoteToForeground(resolveAccountLabel())
        auth.addAuthStateListener(authListener)
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            stopSelf()
        } else {
            attachListenersForUid(currentUid)
            ImaChatNotificationSyncJobService.schedulePeriodic(applicationContext)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground(resolveAccountLabel())
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            detachListeners()
            stopSelf()
            return START_NOT_STICKY
        }
        if (currentUid != attachedUid) {
            attachListenersForUid(currentUid)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTimeout(startId: Int, fgsType: Int) {
        ImaChatNotificationSyncJobService.scheduleImmediateCheck(applicationContext)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (!auth.currentUser?.uid.isNullOrBlank()) {
            ImaChatNotificationSyncJobService.scheduleImmediateCheck(applicationContext)
        }
    }

    override fun onDestroy() {
        auth.removeAuthStateListener(authListener)
        detachListeners()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(accountLabel: String?) {
        val notification = ImaChatNotificationHelper.buildBackgroundSyncNotification(
            context = applicationContext,
            accountLabel = accountLabel
        )
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                ImaChatNotificationHelper.SYNC_NOTIFICATION_ID,
                notification,
                fgType
            )
        }
    }

    private fun resolveAccountLabel(): String? {
        val user = auth.currentUser ?: return null
        return user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
    }

    @Synchronized
    private fun attachListenersForUid(uid: String) {
        detachListeners()
        attachedUid = uid
        sessionStartMs = System.currentTimeMillis()
        latestRooms = emptyList()
        latestNotifications = emptyList()
        latestBroadcasts = emptyList()
        latestBlockedUids = emptySet()
        latestSettings = UserSettings(uid = uid)

        val db = FirestoreProvider.get(applicationContext)

        registrations += db.collection("users").document(uid)
            .collection("settings").document("preferences")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                latestSettings = snap.toObject(
                    UserSettings::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserSettings(uid = uid)
                dispatchAllInBackground(uid)
            }

        registrations += db.collection("users").document(uid)
            .collection("blocked_users")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                latestBlockedUids = snap.toObjects(BlockedUser::class.java)
                    .map { it.blockedUid }
                    .filter { it.isNotBlank() }
                    .toSet()
            }

        registrations += db.collection("public_profiles")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                latestDirectory = snap.toObjects(
                    PublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

        registrations += db.collection("chats")
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                latestRooms = snap.toObjects(
                    ChatRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { uid !in it.hiddenByUids }
                dispatchChatsInBackground(uid)
            }

        registrations += db.collection("notifications")
            .whereEqualTo("recipientUid", uid)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                latestNotifications = snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        NotificationItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.filter {
                    it.type != NotificationType.MESSAGE.name &&
                        it.type != NotificationType.GROUP.name
                }
                dispatchUserNotificationsInBackground(uid)
            }

        registrations += db.collection("system_notifications")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                latestBroadcasts = snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        SystemNotificationBroadcast::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }
                dispatchBroadcastsInBackground()
            }
    }

    @Synchronized
    private fun detachListeners() {
        registrations.forEach { reg ->
            runCatching { reg.remove() }
        }
        registrations.clear()
        attachedUid = null
    }

    private fun dispatchAllInBackground(uid: String) {
        dispatchChatsInBackground(uid)
        dispatchUserNotificationsInBackground(uid)
        dispatchBroadcastsInBackground()
    }

    private fun dispatchChatsInBackground(uid: String) {
        val rooms = latestRooms
        if (rooms.isEmpty()) return
        val directory = latestDirectory
        val blocked = latestBlockedUids
        val settings = latestSettings
        val startMs = sessionStartMs
        serviceScope.launch {
            ImaChatNotificationHelper.dispatchIncomingChatNotifications(
                context = applicationContext,
                currentUid = uid,
                rooms = rooms,
                directoryProfiles = directory,
                blockedUids = blocked,
                activeOpenChatId = ImaChatForegroundState.activeChatId,
                isAppInForeground = ImaChatForegroundState.isInForeground,
                msgNotificationsEnabled = settings.msgNotifications,
                groupNotificationsEnabled = settings.groupNotifications,
                soundEnabled = settings.soundEnabled,
                vibrateEnabled = settings.vibrateEnabled,
                sessionStartMs = startMs
            )
        }
    }

    private fun dispatchUserNotificationsInBackground(uid: String) {
        val items = latestNotifications
        if (items.isEmpty()) return
        val blocked = latestBlockedUids
        val settings = latestSettings
        serviceScope.launch {
            ImaChatNotificationHelper.dispatchIncomingUserNotifications(
                context = applicationContext,
                currentUid = uid,
                items = items,
                blockedUids = blocked,
                settings = settings,
                isViewingNotifications = ImaChatForegroundState.isViewingNotifications,
                isAppInForeground = ImaChatForegroundState.isInForeground
            )
        }
    }

    private fun dispatchBroadcastsInBackground() {
        val broadcasts = latestBroadcasts
        if (broadcasts.isEmpty()) return
        val settings = latestSettings
        serviceScope.launch {
            ImaChatNotificationHelper.dispatchUnseenBroadcasts(
                context = applicationContext,
                broadcasts = broadcasts,
                soundEnabled = settings.soundEnabled,
                vibrateEnabled = settings.vibrateEnabled
            )
        }
    }

    companion object {
        fun startSafely(context: Context) {
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid.isNullOrBlank()) return
            val appContext = context.applicationContext
            ImaChatNotificationHelper.ensureChannel(appContext)
            ImaChatNotificationSyncJobService.schedulePeriodic(appContext)
            val intent = Intent(appContext, ImaChatMessageSyncService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appContext, intent)
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                appContext.stopService(Intent(appContext, ImaChatMessageSyncService::class.java))
            }
            ImaChatNotificationSyncJobService.cancelAll(appContext)
        }
    }
}
