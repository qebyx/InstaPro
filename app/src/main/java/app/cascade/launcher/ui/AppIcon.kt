package app.cascade.launcher.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import app.cascade.launcher.data.AppEntry
import kotlin.math.abs
import kotlin.math.min

/** Stable colour per package, used by the abstract icon packs. */
fun colorForPackage(packageName: String, accent: Color, mode: String): Color {
    if (mode == "theme" || mode == "mono") return accent
    var h = abs(packageName.hashCode())
    val hue = (h % 360).toFloat()
    h /= 360
    val sat = 0.45f + (h % 30) / 100f
    val value = 0.75f + (h % 15) / 100f
    return Color.hsv(hue, sat, value)
}

fun shapeFor(key: String): androidx.compose.ui.graphics.Shape = when (key) {
    "circle" -> CircleShape
    "rounded" -> RoundedCornerShape(28)
    else -> RoundedCornerShape(30)
}

@Composable
fun AppIcon(
    entry: AppEntry?,
    drawable: Drawable?,
    label: String,
    size: Dp,
    pack: String,
    tintMode: String,
    shape: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val shapeObj = shapeFor(shape)
    val context = LocalContext.current
    val letter = remember(label) { label.trim().take(1).uppercase().ifEmpty { "?" } }
    val baseColor = remember(entry?.key, accent, tintMode) {
        colorForPackage(entry?.packageName ?: label, accent, tintMode)
    }

    if (pack == "system" || drawable == null) {
        if (drawable != null) {
            AndroidView(
                modifier = modifier.size(size).clip(shapeObj),
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageDrawable(drawable)
                        setLayerType(ImageView.LAYER_TYPE_SOFTWARE, null)
                    }
                },
                update = { it.setImageDrawable(drawable) }
            )
        } else {
            Box(modifier = modifier.size(size).clip(shapeObj).then(Modifier))
            Canvas(modifier = modifier.size(size).clip(shapeObj)) {
                drawCircle(color = baseColor, radius = this.size.minDimension / 2f)
                drawTextCentered(letter, this.size.width, this.size.height, Color.White)
            }
        }
        return
    }

    Canvas(modifier = modifier.size(size).clip(shapeObj)) {
        val w = this.size.width
        val h = this.size.height
        val r = min(w, h) / 2f
        val stroke = w * 0.085f
        when (pack) {
            "dots" -> drawCircle(color = baseColor, radius = r * 0.42f)
            "outline" -> {
                drawCircle(color = baseColor, radius = r * 0.88f, style = Stroke(width = stroke))
                drawTextCentered(letter, w, h, baseColor, alpha = 0.9f)
            }
            "outlineChroma" -> {
                drawCircle(color = baseColor, radius = r * 0.88f, style = Stroke(width = stroke))
                drawTextCentered(letter, w, h, baseColor.copy(alpha = 0.35f))
            }
            "material" -> {
                drawRoundRect(
                    color = baseColor.copy(alpha = 0.16f),
                    cornerRadius = CornerRadius(w * 0.32f, h * 0.32f),
                    size = Size(w, h)
                )
                drawTextCentered(letter, w, h, baseColor)
            }
            "sticker" -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(baseColor, baseColor.copy(alpha = 0.55f)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    cornerRadius = CornerRadius(w * 0.3f, h * 0.3f),
                    size = Size(w, h)
                )
                drawTextCentered(letter, w, h, Color.White)
            }
            else -> {
                drawRoundRect(
                    color = baseColor.copy(alpha = 0.9f),
                    cornerRadius = CornerRadius(w * 0.3f, h * 0.3f),
                    size = Size(w, h)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTextCentered(
    text: String,
    w: Float,
    h: Float,
    color: Color,
    alpha: Float = 1f,
) {
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            this.color = color.copy(alpha = alpha).toArgb()
            textSize = w * 0.44f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            isFakeBoldText = true
        }
        val baseline = h / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.nativeCanvas.drawText(text, w / 2f, baseline, paint)
    }
}
