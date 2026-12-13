package app.cascade.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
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

    @Test
    fun homeScreenRenders() {
        val app = ApplicationProvider.getApplicationContext<LauncherApp>()
        runBlocking { app.apps.refresh() }
        app.settings.update {
            it.copy(themeName = "Midnight", wallpaper = "gradient", favorites = emptyList(), pro = true)
        }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        save(drawView(activity.window.decorView, 1080, 2340), "home.png")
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
