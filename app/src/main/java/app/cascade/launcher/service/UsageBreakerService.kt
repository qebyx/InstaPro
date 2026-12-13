package app.cascade.launcher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import app.cascade.launcher.LauncherApp
import app.cascade.launcher.util.Permissions

/**
 * Watches the foreground app and posts a gentle reminder after 5, 10, 20, 30,
 * 45, 60, 90, 120, 180 and 240 minutes of continuous use.
 */
class UsageBreakerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var currentPackage: String? = null
    private var sessionStart = 0L
    private var lastReminderIndex = -1

    private val tick = object : Runnable {
        override fun run() {
            check()
            handler.postDelayed(this, 15_000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun check() {
        if (!Permissions.hasUsageAccess(this)) return
        val settings = LauncherApp.instance.settings.current
        if (!settings.usageBreaker) {
            stopSelf()
            return
        }
        val usm = getSystemService(UsageStatsManager::class.java) ?: return
        val end = System.currentTimeMillis()
        val events = usm.queryEvents(end - 60_000, end)
        var foreground: String? = null
        val event = android.app.usage.UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                foreground = event.packageName
            }
        }
        val fg = foreground ?: return
        if (fg != currentPackage) {
            currentPackage = fg
            sessionStart = end
            lastReminderIndex = -1
            return
        }
        if (fg !in settings.usageBreakerApps) return
        val minutes = (end - sessionStart) / 60_000L
        val thresholds = longArrayOf(5, 10, 20, 30, 45, 60, 90, 120, 180, 240)
        val index = thresholds.indexOfLast { minutes >= it }
        if (index > lastReminderIndex) {
            lastReminderIndex = index
            remind(fg, minutes)
        }
    }

    private fun remind(pkg: String, minutes: Long) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val label = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault("this app")
        val channelId = "usage_breaker"
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Usage Breaker", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val n = Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$minutes minutes in $label")
            .setContentText("Do you want to keep going, or do something else?")
            .setAutoCancel(true)
            .build()
        if (Permissions.canPostNotifications(this)) nm.notify(pkg.hashCode(), n)
    }

    private fun startForegroundNotification() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channelId = "usage_breaker_service"
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Usage Breaker monitor", NotificationManager.IMPORTANCE_MIN)
        )
        val n = Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("Usage Breaker is on")
            .setContentText("Watching the apps you selected")
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(77, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(77, n)
        }
    }

    companion object {
        fun start(context: Context) {
            runCatching {
                context.startForegroundService(Intent(context, UsageBreakerService::class.java))
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, UsageBreakerService::class.java)) }
        }
    }
}
