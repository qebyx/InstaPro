package app.cascade.launcher.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class NotifInfo(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val time: Long,
    val canReply: Boolean,
    val replyKey: String?,
)

data class NowPlaying(
    val packageName: String,
    val title: String,
    val artist: String,
    val playing: Boolean,
)

/** Holds notification data so the home screen can show it inline and in pop-ups. */
object NotificationRepository {
    private val _notifications = MutableStateFlow<Map<String, List<NotifInfo>>>(emptyMap())
    val notifications: StateFlow<Map<String, List<NotifInfo>>> = _notifications

    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected

    fun init(context: Context) {
        _listenerConnected.value = NotificationManagerAccess.enabled(context)
    }

    fun setConnected(connected: Boolean) {
        _listenerConnected.value = connected
    }

    fun publish(map: Map<String, List<NotifInfo>>) {
        _notifications.value = map
    }

    fun setNowPlaying(np: NowPlaying?) {
        _nowPlaying.value = np
    }

    fun count(pkg: String): Int = (_notifications.value[pkg] ?: emptyList()).size

    fun forPackage(pkg: String): List<NotifInfo> = _notifications.value[pkg] ?: emptyList()
}

object NotificationManagerAccess {
    fun enabled(context: Context): Boolean {
        val flat = android.provider.Settings.Secure.getString(
            context.contentResolver, "enabled_notification_listeners"
        ) ?: return false
        return flat.split(":").any { it.contains(context.packageName) }
    }
}

class NotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationRepository.setConnected(true)
        rebuild()
    }

    override fun onListenerDisconnected() {
        NotificationRepository.setConnected(false)
        NotificationRepository.publish(emptyMap())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        rebuild()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        rebuild()
    }

    private fun rebuild() {
        val grouped = mutableMapOf<String, MutableList<NotifInfo>>()
        val active = runCatching { activeNotifications }.getOrNull() ?: emptyArray()
        for (sbn in active) {
            val n = sbn.notification ?: continue
            if (sbn.isOngoing && n.flags and Notification.FLAG_ONGOING_EVENT != 0 && n.category == Notification.CATEGORY_SERVICE) continue
            if (sbn.packageName == packageName) continue
            val extras: Bundle = n.extras ?: Bundle()
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: continue
            val text = (extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString().orEmpty()
            val replyAction = n.actions?.firstOrNull { action ->
                action.remoteInputs?.any { it.allowFreeFormInput } == true
            }
            val info = NotifInfo(
                key = sbn.key ?: "${sbn.packageName}-${sbn.id}",
                packageName = sbn.packageName,
                title = title,
                text = text,
                time = sbn.postTime,
                canReply = replyAction != null,
                replyKey = replyAction?.remoteInputs?.firstOrNull { it.allowFreeFormInput }?.resultKey,
            )
            grouped.getOrPut(sbn.packageName) { mutableListOf() }.add(info)
        }
        val sorted = grouped.mapValues { (_, v) -> v.sortedByDescending { it.time } }
        NotificationRepository.publish(sorted)
        refreshMedia()
    }

    private fun refreshMedia() {
        try {
            val msm = getSystemService(android.media.session.MediaSessionManager::class.java)
            if (msm == null) {
                NotificationRepository.setNowPlaying(null)
                return
            }
            val controller = msm.getActiveSessions(
                android.content.ComponentName(this, NotificationService::class.java)
            ).firstOrNull()
            if (controller == null) {
                NotificationRepository.setNowPlaying(null)
                return
            }
            val md = controller.metadata
            NotificationRepository.setNowPlaying(
                NowPlaying(
                    packageName = controller.packageName,
                    title = md?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE) ?: "Now playing",
                    artist = md?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST) ?: "",
                    playing = controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING,
                )
            )
        } catch (t: Throwable) {
            Log.w("Cascade", "media refresh", t)
        }
    }

    override fun onNotificationRankingUpdate(rankingMap: android.service.notification.NotificationListenerService.RankingMap?) {
        refreshMedia()
    }

    companion object {
        /** Sends a direct reply to a notification using its RemoteInput. */
        fun reply(context: Context, notif: NotifInfo, message: String): Boolean {
            return runCatching {
                val svc = InstanceHolder.service ?: return false
                val sbn = svc.activeNotifications?.firstOrNull { it.key == notif.key } ?: return false
                val action = sbn.notification.actions?.firstOrNull { a ->
                    a.remoteInputs?.any { it.allowFreeFormInput } == true
                } ?: return false
                val remoteInput = action.remoteInputs.first { it.allowFreeFormInput }
                val intent = Intent().addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val results = Bundle().apply { putCharSequence(remoteInput.resultKey, message) }
                android.app.RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, results)
                action.actionIntent.send(context, 0, intent)
                true
            }.getOrDefault(false)
        }

        fun toggleMediaPlayPause(context: Context) {
            try {
                val msm = context.getSystemService(android.media.session.MediaSessionManager::class.java) ?: return
                val controller = msm.getActiveSessions(
                    android.content.ComponentName(context, NotificationService::class.java)
                ).firstOrNull() ?: return
                if (controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
            } catch (t: Throwable) {
                Log.w("Cascade", "media toggle", t)
            }
        }
    }

    object InstanceHolder {
        var service: NotificationService? = null
    }

    override fun onCreate() {
        super.onCreate()
        InstanceHolder.service = this
    }

    override fun onDestroy() {
        InstanceHolder.service = null
        super.onDestroy()
    }
}
