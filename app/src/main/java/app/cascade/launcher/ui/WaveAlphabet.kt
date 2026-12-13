package app.cascade.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import android.os.SystemClock
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlin.math.abs
import kotlin.math.exp

/**
 * The wave alphabet. Letters are distributed along a vertical track. The letters
 * closest to the finger swell and push the others away, so the column ripples like
 * falling water while you scrub. Releasing jumps the app list to that letter.
 */
@Composable
fun WaveAlphabet(
    letters: List<Char>,
    accent: Color,
    modifier: Modifier = Modifier,
    onLetterSelected: (Char) -> Unit,
    onScrubEnd: () -> Unit,
    onDoubleTapAlphabet: () -> Unit = {},
) {
    if (letters.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val touchIndex = remember { Animatable(0f) }
    var targetIndex by remember { mutableFloatStateOf(0f) }
    var active by remember { mutableFloatStateOf(0f) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var lastTap = 0L
    var lastLetter by remember { mutableStateOf(letters.first()) }
    var pressed by remember { mutableStateOf(false) }
    val currentOnLetter by rememberUpdatedState(onLetterSelected)
    val currentOnEnd by rememberUpdatedState(onScrubEnd)
    val currentOnDouble by rememberUpdatedState(onDoubleTapAlphabet)

    LaunchedEffect(targetIndex) {
        touchIndex.animateTo(targetIndex, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 900f))
    }

    val base = 15f
    val swell = 12f
    val amplitudeDenominator = 3.2f

    fun weights(t: Float): FloatArray {
        val n = letters.size
        val raw = FloatArray(n)
        var total = 0f
        for (i in 0 until n) {
            val d = i - t
            val w = base + swell * exp(-(d * d) / (2f * amplitudeDenominator * amplitudeDenominator))
            raw[i] = w
            total += w
        }
        for (i in 0 until n) raw[i] /= total
        return raw
    }

    fun indexAt(y: Float): Int {
        if (area.height == 0) return 0
        val w = weights(active)
        var acc = 0f
        for (i in w.indices) {
            val h = w[i] * area.height
            if (y < acc + h / 2f) return i
            acc += h
        }
        return letters.lastIndex
    }

    Box(
        modifier = modifier
            .width(46.dp)
            .fillMaxHeight()
            .onSizeChanged { area = it }
            .pointerInput(letters, area) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    val idx = indexAt(down.position.y)
                    active = idx.toFloat()
                    targetIndex = idx.toFloat()
                    val now = SystemClock.uptimeMillis()
                    if (now - lastTap < 320) {
                        currentOnDouble()
                        lastTap = 0
                    } else {
                        lastTap = now
                    }
                    lastLetter = letters[idx]
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnLetter(letters[idx])
                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        if (abs(change.position.y - down.position.y) > 2f) moved = true
                        val i2 = indexAt(change.position.y)
                        if (i2 != active.toInt()) {
                            active = i2.toFloat()
                            targetIndex = i2.toFloat()
                            lastLetter = letters[i2]
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnLetter(letters[i2])
                        }
                        change.consume()
                    }
                    pressed = false
                    if (moved) currentOnEnd()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxHeight().width(46.dp)) {
            val w = weights(touchIndex.value)
            val totalHeight = area.height.toFloat()
            var y = 0f
            for (i in letters.indices) {
                val h = w[i] * totalHeight
                val centerY = y + h / 2f
                val dist = abs(i - touchIndex.value)
                val proximity = exp(-(dist * dist) / 4f).toFloat()
                val fontSize = with(density) { (11f + 6f * proximity).sp.toPx() }
                val layout = textMeasurer.measure(
                    text = letters[i].toString(),
                    style = TextStyle(
                        fontSize = with(density) { fontSize.toSp() },
                        fontWeight = if (proximity > 0.55f) FontWeight.Bold else FontWeight.Medium,
                        color = if (proximity > 0.35f) Color.White else Color.White.copy(alpha = 0.45f + 0.35f * proximity),
                        shadow = Shadow(color = Color(0x99000000), offset = Offset(0f, 1f), blurRadius = 8f),
                    )
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset((area.width - layout.size.width) / 2f, centerY - layout.size.height / 2f),
                )
                if (pressed && proximity > 0.85f) {
                    drawCircle(
                        color = accent.copy(alpha = 0.14f),
                        radius = h * 0.42f,
                        center = Offset(area.width / 2f, centerY),
                    )
                }
                y += h
            }
        }
    }
}
