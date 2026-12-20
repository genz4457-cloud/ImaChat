package com.example.core.notifications

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.core.firebase.FirestoreProvider
import com.example.core.model.BlockedUser
import com.example.core.model.CallStatus
import com.example.core.model.ChatRoom
import com.example.core.model.GroupVoiceCall
import com.example.core.model.NotificationItem
import com.example.core.model.NotificationType
import com.example.core.model.PublicProfile
import com.example.core.model.SystemNotificationBroadcast
import com.example.core.model.UserSettings
import com.example.core.model.VoiceCall
import com.example.core.util.ImaChatNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ImaChatNotificationSyncJobService : JobService() {

    private var activeJob: Job? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) {
            return false
        }

        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                syncOnce(applicationContext, uid)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    private suspend fun syncOnce(context: Context, uid: String) = coroutineScope {
        val db = FirestoreProvider.get(context)
        val settingsDeferred = async {
            runCatching {
                db.collection("users").document(uid)
                    .collection("settings").document("preferences")
                    .get()
                    .await()
                    .toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrNull() ?: UserSettings(uid = uid)
        }
        val blockedDeferred = async {
            runCatching {
                db.collection("users").document(uid)
                    .collection("blocked_users")
                    .get()
                    .await()
                    .toObjects(BlockedUser::class.java)
                    .map { it.blockedUid }
                    .filter { it.isNotBlank() }
                    .toSet()
            }.getOrDefault(emptySet())
        }
        val profilesDeferred = async {
            runCatching {
                db.collection("public_profiles")
                    .get()
                    .await()
                    .toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrDefault(emptyList())
        }
        val chatsDeferred = async {
            runCatching {
                db.collection("chats")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                    .toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { uid !in it.hiddenByUids }
            }.getOrDefault(emptyList())
        }
        val userNotificationsDeferred = async {
            runCatching {
                db.collection("notifications")
                    .whereEqualTo("recipientUid", uid)
                    .get()
                    .await()
                    .documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            NotificationItem::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }
                    .filter {
                        it.type != NotificationType.MESSAGE.name &&
                            it.type != NotificationType.GROUP.name
                    }
            }.getOrDefault(emptyList())
        }
        val broadcastsDeferred = async {
            runCatching {
                db.collection("system_notifications")
                    .get()
                    .await()
                    .documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            SystemNotificationBroadcast::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }
            }.getOrDefault(emptyList())
        }
        val callsDeferred = async {
            runCatching {
                db.collection("calls")
                    .whereArrayContains("participantUids", uid)
                    .get()
                    .await()
                    .toObjects(VoiceCall::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrDefault(emptyList())
        }
        val groupCallsDeferred = async {
            runCatching {
                db.collection("group_calls")
                    .whereArrayContains("participantUids", uid)
                    .get()
                    .await()
                    .toObjects(GroupVoiceCall::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrDefault(emptyList())
        }

        val settings = settingsDeferred.await()
        val blockedUids = blockedDeferred.await()
        val profiles = profilesDeferred.await()
        val chats = chatsDeferred.await()
        val notifications = userNotificationsDeferred.await()
        val broadcasts = broadcastsDeferred.await()
        val calls = callsDeferred.await()
        val groupCalls = groupCallsDeferred.await()
        val nowMs = System.currentTimeMillis()

        if (settings.callNotifications) {
            calls.forEach { call ->
                if (call.id.isBlank() || call.calleeUid != uid || call.status != CallStatus.RINGING.name) return@forEach
                if (call.callerUid in blockedUids) return@forEach
                val createdMs = call.createdAt?.toDate()?.time ?: nowMs
                if ((nowMs - createdMs) in -10_000L..65_000L) {
                    val sorted = listOf(call.callerUid, call.calleeUid).sorted()
                    ImaChatNotificationHelper.showIncomingCallNotification(
                        context = context,
                        callId = call.id,
                        callerName = call.callerDisplayName,
                        callerUsername = call.callerUsername,
                        soundEnabled = settings.soundEnabled,
                        vibrateEnabled = settings.callVibrate && settings.vibrateEnabled,
                        chatId = "dm_${sorted[0]}_${sorted[1]}",
                        deduplicate = true
                    )
                }
            }
            groupCalls.forEach { gCall ->
                if (gCall.id.isBlank() || gCall.startedByUid == uid || gCall.status != CallStatus.RINGING.name) return@forEach
                if (uid in gCall.joinedUids || uid in gCall.declinedUids || gCall.startedByUid in blockedUids) return@forEach
                val createdMs = gCall.createdAt?.toDate()?.time ?: nowMs
                if ((nowMs - createdMs) in -10_000L..65_000L) {
                    ImaChatNotificationHelper.showIncomingCallNotification(
                        context = context,
                        callId = "grp_${gCall.id}",
                        callerName = gCall.groupName.ifBlank { "Grup Araması" },
                        callerUsername = gCall.startedByUsername.ifBlank { "grup" },
                        soundEnabled = settings.soundEnabled,
                        vibrateEnabled = settings.callVibrate && settings.vibrateEnabled,
                        chatId = gCall.chatId,
                        deduplicate = true
                    )
                }
            }
        }

        ImaChatNotificationHelper.dispatchIncomingChatNotifications(
            context = context,
            currentUid = uid,
            rooms = chats,
            directoryProfiles = profiles,
            blockedUids = blockedUids,
            activeOpenChatId = ImaChatForegroundState.activeChatId,
            isAppInForeground = ImaChatForegroundState.isInForeground,
            msgNotificationsEnabled = settings.msgNotifications,
            groupNotificationsEnabled = settings.groupNotifications,
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled,
            sessionStartMs = nowMs,
            nowMs = nowMs
        )

        ImaChatNotificationHelper.dispatchIncomingUserNotifications(
            context = context,
            currentUid = uid,
            items = notifications,
            blockedUids = blockedUids,
            settings = settings,
            isViewingNotifications = ImaChatForegroundState.isViewingNotifications,
            isAppInForeground = ImaChatForegroundState.isInForeground,
            nowMs = nowMs
        )

        ImaChatNotificationHelper.dispatchUnseenBroadcasts(
            context = context,
            broadcasts = broadcasts,
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled,
            nowMs = nowMs
        )
    }

    companion object {
        private const val PERIODIC_JOB_ID = 41010
        private const val IMMEDIATE_JOB_ID = 41011
        private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1000L

        fun schedulePeriodic(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val existing = scheduler.getPendingJob(PERIODIC_JOB_ID)
            if (existing != null) return

            val component = ComponentName(context, ImaChatNotificationSyncJobService::class.java)
            val jobInfo = JobInfo.Builder(PERIODIC_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .setPeriodic(PERIODIC_INTERVAL_MS)
                .build()
            runCatching { scheduler.schedule(jobInfo) }
        }

        fun scheduleImmediateCheck(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val component = ComponentName(context, ImaChatNotificationSyncJobService::class.java)
            val jobInfo = JobInfo.Builder(IMMEDIATE_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setMinimumLatency(1_500L)
                .setOverrideDeadline(30_000L)
                .build()
            runCatching { scheduler.schedule(jobInfo) }
        }

        fun cancelAll(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            runCatching {
                scheduler.cancel(PERIODIC_JOB_ID)
                scheduler.cancel(IMMEDIATE_JOB_ID)
            }
        }
    }
}
