package app.cascade.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cascade.launcher.service.UsageBreakerService
import app.cascade.launcher.ui.HomeScreen
import app.cascade.launcher.ui.SettingsActivity
import app.cascade.launcher.util.Permissions
import app.cascade.launcher.util.ScreenLock

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val app = application as LauncherApp
        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            Surface(color = Color.Transparent, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    HomeScreen(
                        settingsRepo = app.settings,
                        appsRepo = app.apps,
                        onOpenSettings = {
                            startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                        },
                    )
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Home: the back gesture does nothing, as in Niagara.
            }
        })
    }

    override fun onResume() {
        super.onResume()
        lifecycleScopeRefresh()
        applyStatusBarVisibility()
    }

    private fun lifecycleScopeRefresh() {
        val app = application as LauncherApp
                lifecycleScope.launch { app.apps.refresh() }
    }

    private fun applyStatusBarVisibility() {
        val app = application as LauncherApp
        val hide = app.settings.current.hideStatusBar
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (hide) controller.hide(WindowInsetsCompat.Type.statusBars()) else controller.show(WindowInsetsCompat.Type.statusBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (app.settings.current.usageBreaker) {
            if (Permissions.hasUsageAccess(this)) {
                UsageBreakerService.start(this)
            }
        } else {
            UsageBreakerService.stop(this)
        }
        if (app.settings.current.doubleTapToSleep && !ScreenLock.isAdmin(this)) {
            // Ask once, only if the feature is on.
            ScreenLock.requestAdmin(this)
        }
    }
}

