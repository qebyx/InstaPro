package app.cascade.launcher.ui

import androidx.compose.ui.graphics.Color

/** A curated one-tap setup, in the spirit of Niagara's ready-made themes. */
data class CascadeTheme(
    val name: String,
    val accent: Long,
    val wallpaperFrom: Long,
    val wallpaperTo: Long,
    val font: String,
    val iconPack: String,
    val clockStyle: String,
    val pro: Boolean,
    val tagline: String,
)

val themes: List<CascadeTheme> = listOf(
    CascadeTheme("Midnight", 0xFF7C9CFF, 0xFF0B0D12, 0xFF151A26, "inter", "material", "stacked", false, "Cool blue on charcoal"),
    CascadeTheme("Paper", 0xFF1F1F1F, 0xFFF3EFE7, 0xFFE4DDD0, "serif", "outline", "split", false, "Warm ink and serif text"),
    CascadeTheme("Mono", 0xFFFFFFFF, 0xFF000000, 0xFF141414, "mono", "dots", "mono", false, "Pure black, pure white"),
    CascadeTheme("Forest", 0xFF6FBF8B, 0xFF0C1712, 0xFF1B2E23, "manrope", "outlineChroma", "minimal", true, "Deep green calm"),
    CascadeTheme("Sand", 0xFFC9A227, 0xFF221D16, 0xFF33291D, "serif", "sticker", "boldDate", true, "Desert dusk"),
    CascadeTheme("Ember", 0xFFFF7A45, 0xFF120C0A, 0xFF2A120C, "grotesk", "sticker", "stacked", true, "Warm accents on black"),
    CascadeTheme("Ocean", 0xFF4FD1C5, 0xFF071A22, 0xFF0E3140, "manrope", "material", "split", true, "Cold light from below"),
    CascadeTheme("Rose", 0xFFFF9BB3, 0xFF1A0F14, 0xFF2C1720, "serif", "outline", "minimal", true, "Soft blush"),
    CascadeTheme("Ink", 0xFFBFD1FF, 0xFF06070A, 0xFF101218, "mono", "outline", "mono", true, "Typewriter night"),
    CascadeTheme("Sunset", 0xFFFFB86B, 0xFF1C0F1A, 0xFF3A1D2E, "grotesk", "sticker", "boldDate", true, "Late golden hour"),
    CascadeTheme("Moss", 0xFFA8C97F, 0xFF10150D, 0xFF222B1B, "inter", "dots", "minimal", true, "Quiet green dots"),
    CascadeTheme("Graphite", 0xFFB9BEC9, 0xFF17181B, 0xFF2A2C31, "manrope", "outline", "split", true, "Neutral and sharp"),
)

val iconPackOptions = listOf(
    "system" to "App icons",
    "dots" to "Dots",
    "outline" to "Outline",
    "outlineChroma" to "Outline Chroma",
    "material" to "Material",
    "sticker" to "Sticker",
)

fun themeByName(name: String): CascadeTheme = themes.firstOrNull { it.name == name } ?: themes.first()

val TextPrimary = Color(0xFFF6F7F9)
val TextSecondary = Color(0xB3F6F7F9)
