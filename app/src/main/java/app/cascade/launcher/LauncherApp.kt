package app.cascade.launcher

import android.app.Application
import app.cascade.launcher.data.AppsRepository
import app.cascade.launcher.data.SettingsRepository
import app.cascade.launcher.service.NotificationRepository

class LauncherApp : Application() {
    lateinit var settings: SettingsRepository
        private set
    lateinit var apps: AppsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settings = SettingsRepository(this)
        apps = AppsRepository(this, settings)
        NotificationRepository.init(this)
    }

    companion object {
        lateinit var instance: LauncherApp
            private set
    }
}
