package app.cascade.launcher.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.cascade.launcher.LauncherApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Plug and Play: shows music apps for a few minutes after headphones or a speaker connect. */
class PlugAndPlayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val enabled = runCatching { LauncherApp.instance.settings.current.plugAndPlay }.getOrDefault(false)
        if (!enabled) return
        val plugged = when (intent.action) {
            Intent.ACTION_HEADSET_PLUG -> intent.getIntExtra("state", 0) == 1
            "android.bluetooth.device.action.ACL_CONNECTED" -> true
            else -> false
        }
        HelmetConnection.set(plugged)
    }
}

object HelmetConnection {
    private val _connectedAt = MutableStateFlow(0L)
    val connectedAt: StateFlow<Long> = _connectedAt

    fun set(connected: Boolean) {
        _connectedAt.value = if (connected) System.currentTimeMillis() else 0L
    }
}
