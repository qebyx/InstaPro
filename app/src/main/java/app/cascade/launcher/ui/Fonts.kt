package app.cascade.launcher.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.cascade.launcher.R

/**
 * Bundled typefaces. All of them are open source (SIL Open Font License), see
 * licenses/fonts. Variable files are declared once per weight so Compose can ask
 * the system for the right instance.
 */
private val inter = FontFamily(
    Font(R.font.inter_variable, FontWeight.Light),
    Font(R.font.inter_variable, FontWeight.Normal),
    Font(R.font.inter_variable, FontWeight.Medium),
    Font(R.font.inter_variable, FontWeight.SemiBold),
    Font(R.font.inter_variable, FontWeight.Bold),
)

private val manrope = FontFamily(
    Font(R.font.manrope_variable, FontWeight.Light),
    Font(R.font.manrope_variable, FontWeight.Normal),
    Font(R.font.manrope_variable, FontWeight.Medium),
    Font(R.font.manrope_variable, FontWeight.SemiBold),
    Font(R.font.manrope_variable, FontWeight.Bold),
)

private val spaceGrotesk = FontFamily(
    Font(R.font.spacegrotesk_variable, FontWeight.Light),
    Font(R.font.spacegrotesk_variable, FontWeight.Normal),
    Font(R.font.spacegrotesk_variable, FontWeight.Medium),
    Font(R.font.spacegrotesk_variable, FontWeight.SemiBold),
    Font(R.font.spacegrotesk_variable, FontWeight.Bold),
)

private val jetBrainsMono = FontFamily(
    Font(R.font.jetbrainsmono_variable, FontWeight.Light),
    Font(R.font.jetbrainsmono_variable, FontWeight.Normal),
    Font(R.font.jetbrainsmono_variable, FontWeight.Medium),
    Font(R.font.jetbrainsmono_variable, FontWeight.SemiBold),
    Font(R.font.jetbrainsmono_variable, FontWeight.Bold),
)

private val instrumentSerif = FontFamily(
    Font(R.font.instrumentserif_regular, FontWeight.Normal),
    Font(R.font.instrumentserif_regular, FontWeight.Medium),
    Font(R.font.instrumentserif_regular, FontWeight.SemiBold),
    Font(R.font.instrumentserif_regular, FontWeight.Bold),
    Font(R.font.instrumentserif_italic, FontWeight.Normal, androidx.compose.ui.text.font.FontStyle.Italic),
)

val fontOptions: List<Pair<String, String>> = listOf(
    "inter" to "Inter",
    "manrope" to "Manrope",
    "grotesk" to "Space Grotesk",
    "serif" to "Instrument Serif",
    "mono" to "JetBrains Mono",
)

/** Resolves a stored font key, including the keys used by older versions. */
fun fontFor(key: String): FontFamily = when (key) {
    "manrope" -> manrope
    "grotesk", "casual" -> spaceGrotesk
    "serif" -> instrumentSerif
    "mono" -> jetBrainsMono
    else -> inter
}

fun labelForFont(key: String): String =
    fontOptions.firstOrNull { it.first == key }?.second ?: "Inter"
