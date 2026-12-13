package app.cascade.launcher.util

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

class LockAdmin : DeviceAdminReceiver()

object ScreenLock {
    fun component(context: Context) = ComponentName(context, LockAdmin::class.java)

    fun isAdmin(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        return dpm.isAdminActive(component(context))
    }

    fun requestAdmin(context: Context) {
        if (isAdmin(context)) return
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Needed for double-tap-to-sleep on the alphabet."
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun lock(context: Context) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return
        if (isAdmin(context)) {
            runCatching { dpm.lockNow() }
        } else {
            requestAdmin(context)
        }
    }
}
