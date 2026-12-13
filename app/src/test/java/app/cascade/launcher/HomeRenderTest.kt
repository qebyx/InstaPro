package app.cascade.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import app.cascade.launcher.data.AppEntry
import app.cascade.launcher.data.Folder
import app.cascade.launcher.ui.PopupOverlay
import app.cascade.launcher.ui.PopupTarget
import app.cascade.launcher.ui.SettingsActivity
import app.cascade.launcher.ui.WaveAlphabet
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
class HomeRenderTest {

    private fun drawView(view: View, width: Int, height: Int): Bitmap {
        repeat(14) {
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(120))
            view.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, width, height)
            ShadowLooper.idleMainLooper()
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private fun save(bitmap: Bitmap, name: String) {
        val out = File("build/screenshots").apply { mkdirs() }.resolve(name)
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREENSHOT=" + out.absolutePath)
    }

    /** Seeds stand-in apps so the rendered list is not empty in the test. */
    private fun seedFakeApps(app: LauncherApp, labels: List<String>) {
        val entries = labels.mapIndexed { i, label ->
            AppEntry(
                key = "com.fake.app$i/com.fake.app$i.MainActivity",
                label = label,
                packageName = "com.fake.app$i",
                className = "com.fake.app$i.MainActivity",
            )
        }
        val field = app.apps.javaClass.getDeclaredField("_apps").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (field.get(app.apps) as kotlinx.coroutines.flow.MutableStateFlow<List<AppEntry>>).value = entries
    }

    @Test
    fun homeScreenRenders() {
        val app = ApplicationProvider.getApplicationContext<LauncherApp>()
        app.settings.update {
            it.copy(
                themeName = "Midnight",
                wallpaper = "gradient",
                favorites = emptyList(),
                pro = true,
                iconPack = "dots",
                iconTint = "theme",
            )
        }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        seedFakeApps(
            app,
            listOf(
                "Box", "Calendar", "Camera", "Files", "Gallery", "Mail", "Maps",
                "Messages", "Music", "Notes", "Podcasts", "Weather",
            )
        )
        drawView(activity.window.decorView, 1080, 2340) // first pass composes the rows
        save(drawView(activity.window.decorView, 1080, 2340), "home.png")
    }

    @Test
    fun settingsRenders() {
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        save(drawView(activity.window.decorView, 1080, 2340), "settings.png")
    }

    @Test
    fun popupRenders() {
        val app = ApplicationProvider.getApplicationContext<LauncherApp>()
        val names = listOf("Notes", "Music", "Gallery", "Mail", "Maps", "Clock", "Camera", "Files")
        val entries = names.mapIndexed { i, n ->
            AppEntry("fake$i", n, "com.example.app$i", "Main", folderId = "f1")
        }
        val settings = app.settings.current.copy(iconPack = "dots", pro = true, themeName = "Midnight")
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFF0B0D12))) {
                PopupOverlay(
                    target = PopupTarget(entries.first(), Folder("f1", "Daily", entries.map { it.key })),
                    settings = settings,
                    appsRepo = app.apps,
                    appsByKey = entries.associateBy { it.key },
                    notifications = emptyList(),
                    onDismiss = {},
                    onOpenApp = {},
                    onAppInfo = {},
                )
            }
        }
        save(drawView(activity.window.decorView, 1080, 2340), "popup.png")
    }

    @Test
    fun alphabetRenders() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            Box(
                Modifier
                    .size(140.dp, 780.dp)
                    .background(Color(0xFF14161B))
            ) {
                WaveAlphabet(
                    letters = ('A'..'Z').toList(),
                    accent = Color(0xFF7C9CFF),
                    modifier = Modifier.fillMaxHeight(),
                    onLetterSelected = {},
                    onScrubEnd = {},
                )
            }
        }
        save(drawView(activity.window.decorView, 420, 2340), "alphabet.png")
    }
}
