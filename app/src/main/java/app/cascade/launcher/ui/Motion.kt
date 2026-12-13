package app.cascade.launcher.ui

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * One place for the feel of the launcher. Short springs, no long eases, and a
 * single duration scale so every layer moves at the same rhythm.
 */
object Motion {
    val gentle = spring<Float>(dampingRatio = 0.92f, stiffness = Spring.StiffnessMediumLow)
    val snappy = spring<Float>(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium)

    const val ENTER_MS = 300
    const val EXIT_MS = 170
    const val STAGGER_MS = 22
    const val STAGGER_MAX = 12

    /** Background blur while a panel is open. Needs Android 12 or newer. */
    const val PANEL_BLUR_DP = 16f
}

val blurSupported: Boolean get() = Build.VERSION.SDK_INT >= 31

/**
 * Blurs everything this modifier is attached to. On Android 11 and older the
 * blur quietly does nothing; callers still dim the layer so the transition reads.
 */
fun Modifier.blurred(radiusDp: Float, enabled: Boolean = true): Modifier {
    if (!blurSupported || !enabled || radiusDp < 0.5f) return this
    return this.graphicsLayer {
        val px = radiusDp * density
        renderEffect = android.graphics.RenderEffect
            .createBlurEffect(px, px, android.graphics.Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    }
}

/** A soft press response for rows and buttons. */
@Composable
fun rememberPressScale(interaction: InteractionSource, pressedScale: Float = 0.965f): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = Motion.snappy,
        label = "press",
    )
    return scale
}
