package app.cascade.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cascade.launcher.data.LauncherSettings
import app.cascade.launcher.service.NowPlaying
import app.cascade.launcher.util.AgendaEvent
import app.cascade.launcher.util.Weather
import app.cascade.launcher.util.WeatherNow
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val clockShadow = Shadow(color = Color(0x66000000), offset = Offset(0f, 2f), blurRadius = 12f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockArea(
    settings: LauncherSettings,
    weather: WeatherNow?,
    events: List<AgendaEvent>,
    battery: Int,
    media: NowPlaying?,
    onClockClick: () -> Unit,
    onClockLongClick: () -> Unit,
    onMediaClick: () -> Unit,
    onMediaToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L * (60 - (System.currentTimeMillis() / 1000 % 60)).toInt().coerceAtLeast(1))
            now = System.currentTimeMillis()
        }
    }
    val date = Date(now)
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }
    val shortDateFmt = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }
    val timeText = timeFmt.format(date)
    val dateText = dateFmt.format(date)
    val shortDate = shortDateFmt.format(date)
    val family = fontFor(settings.fontFamily)
    val accent = Color(settings.accent)

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 26.dp)) {
        if (!settings.hideClock) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(onClick = onClockClick, onLongClick = onClockLongClick)
                    .padding(vertical = 4.dp)
            ) {
                Crossfade(
                    targetState = settings.clockStyle,
                    animationSpec = androidx.compose.animation.core.tween(220),
                    label = "clock",
                ) { style ->
                    when (style) {
                        "minimal" -> Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                timeText,
                                color = TextPrimary,
                                fontFamily = family,
                                fontSize = (46 * settings.fontScale).sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-1).sp,
                                style = TextStyle(shadow = clockShadow, fontFeatureSettings = "tnum"),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                shortDate,
                                color = TextSecondary,
                                fontFamily = family,
                                fontSize = (14 * settings.fontScale).sp,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        "split" -> Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                timeText,
                                color = TextPrimary,
                                fontFamily = family,
                                fontSize = (50 * settings.fontScale).sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(shadow = clockShadow, fontFeatureSettings = "tnum"),
                            )
                            Text(
                                dateText,
                                color = TextSecondary,
                                fontFamily = family,
                                fontSize = (13 * settings.fontScale).sp,
                                textAlign = TextAlign.End,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                        }
                        "boldDate" -> Column {
                            Text(
                                dateText.uppercase(),
                                color = TextPrimary,
                                fontFamily = family,
                                fontSize = (30 * settings.fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = (32 * settings.fontScale).sp,
                                style = TextStyle(shadow = clockShadow),
                            )
                            Text(
                                timeText,
                                color = accent,
                                fontFamily = family,
                                fontSize = (20 * settings.fontScale).sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        "mono" -> Column {
                            Text(
                                "[ $timeText ]",
                                color = TextPrimary,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = (42 * settings.fontScale).sp,
                                fontWeight = FontWeight.Normal,
                                style = TextStyle(shadow = clockShadow, fontFeatureSettings = "tnum"),
                            )
                            Text(
                                dateText.lowercase(),
                                color = accent.copy(alpha = 0.85f),
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = (13 * settings.fontScale).sp,
                            )
                        }
                        else -> Column {
                            Text(
                                timeText,
                                color = TextPrimary,
                                fontFamily = family,
                                fontSize = (62 * settings.fontScale).sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-2).sp,
                                lineHeight = (64 * settings.fontScale).sp,
                                style = TextStyle(shadow = clockShadow, fontFeatureSettings = "tnum"),
                            )
                            Text(
                                dateText,
                                color = TextSecondary,
                                fontFamily = family,
                                fontSize = (14 * settings.fontScale).sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (settings.showWeather && weather != null) {
                        Text(
                            "${Weather.gorilla(weather.code)} ${weather.tempC}°",
                            color = TextPrimary,
                            fontSize = (13 * settings.fontScale).sp,
                            fontFamily = family,
                            style = TextStyle(shadow = clockShadow),
                        )
                        Text(
                            "  ${Weather.description(weather.code)}",
                            color = TextSecondary,
                            fontSize = (13 * settings.fontScale).sp,
                            fontFamily = family,
                        )
                        Dot()
                    }
                    if (settings.showAgenda && events.isNotEmpty()) {
                        Text(
                            "${events.first().time} · ${events.first().title}",
                            color = TextSecondary,
                            fontSize = (13 * settings.fontScale).sp,
                            fontFamily = family,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Dot()
                    }
                    if (settings.showBattery) {
                        Text(
                            "$battery%",
                            color = TextSecondary,
                            fontSize = (12 * settings.fontScale).sp,
                            fontFamily = family,
                        )
                    }
                }
            }
        }

        if (settings.showMedia && media != null) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .clickable { onMediaClick() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        media.title,
                        color = TextPrimary,
                        fontSize = (13 * settings.fontScale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = family,
                    )
                    if (media.artist.isNotBlank()) {
                        Text(
                            media.artist,
                            color = TextSecondary,
                            fontSize = (11 * settings.fontScale).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    if (media.playing) "❚❚" else "▶",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onMediaToggle() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Dot() {
    Spacer(Modifier.width(8.dp))
    Text("·", color = TextSecondary, fontSize = 13.sp)
    Spacer(Modifier.width(8.dp))
}
