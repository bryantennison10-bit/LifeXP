package com.example.lifexp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colors that Material's ColorScheme doesn't cover (status, gold, gradients). */
@Immutable
data class ExtraColors(
    val success: Color,
    val warning: Color,
    val danger: Color,
    val gold: Color,
    val cardBorder: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color
)

/**
 * The accent the person picks in Profile. [dark] is used on the charcoal dark theme (bright and
 * punchy), [light] on the light theme (deeper, so text stays readable), [partner] is the second
 * colour of gradients.
 */
enum class AppAccent(
    val label: String,
    val dark: Color,
    val light: Color,
    val darkPartner: Color,
    val lightPartner: Color
) {
    VIOLET("Violet", Color(0xFFA78BFA), Color(0xFF7C3AED), Color(0xFFF472B6), Color(0xFFEC4899)),
    PINK("Pink", Color(0xFFFF6FB5), Color(0xFFDB2777), Color(0xFFFFA24C), Color(0xFFF97316)),
    LIME("Lime", Color(0xFFB6F23A), Color(0xFF4D7C0F), Color(0xFF2DD4BF), Color(0xFF0D9488)),
    ORANGE("Orange", Color(0xFFFF9A4D), Color(0xFFEA580C), Color(0xFFFFD166), Color(0xFFF59E0B)),
    CYAN("Cyan", Color(0xFF4DD8F0), Color(0xFF0891B2), Color(0xFFA78BFA), Color(0xFF7C3AED))
}

private val LocalExtraColors = staticCompositionLocalOf {
    ExtraColors(
        success = Color(0xFF22A55B),
        warning = Color(0xFFF59E0B),
        danger = Color(0xFFEF4444),
        gold = Color(0xFFF5A524),
        cardBorder = DayOutline,
        gradientStart = DayPrimary,
        gradientEnd = DaySecondary,
        backgroundTop = DayBgTop,
        backgroundBottom = DayBgBottom
    )
}

/** Usage: MaterialTheme.xp.success */
val MaterialTheme.xp: ExtraColors
    @Composable
    get() = LocalExtraColors.current

private val DarkOnAccent = Color(0xFF14101F)

private fun darkScheme(accent: AppAccent) = darkColorScheme(
    primary = accent.dark,
    onPrimary = DarkOnAccent,
    primaryContainer = NightSurfaceHigh,
    onPrimaryContainer = accent.dark,
    secondary = accent.darkPartner,
    onSecondary = DarkOnAccent,
    secondaryContainer = NightSurfaceHigh,
    onSecondaryContainer = NightOnSurface,
    tertiary = Color(0xFF5EEAD4),
    onTertiary = DarkOnAccent,
    background = NightBgTop,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    error = XPDanger,
    // Backgrounds of dialogs, menus, date/time pickers and sheets.
    surfaceContainerLowest = NightSurface,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceHigh,
    surfaceContainerHigh = NightSurface,
    surfaceContainerHighest = NightSurfaceHigh
)

private fun lightScheme(accent: AppAccent) = lightColorScheme(
    primary = accent.light,
    onPrimary = Color.White,
    primaryContainer = accent.light.copy(alpha = 0.14f).compositeOver(DaySurface),
    onPrimaryContainer = accent.light,
    secondary = accent.lightPartner,
    onSecondary = Color.White,
    secondaryContainer = accent.lightPartner.copy(alpha = 0.14f).compositeOver(DaySurface),
    onSecondaryContainer = DayOnSurface,
    tertiary = DayTertiary,
    onTertiary = Color.White,
    background = DayBgTop,
    onBackground = DayOnSurface,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = accent.light.copy(alpha = 0.10f).compositeOver(Color(0xFFF1F1F7)),
    onSurfaceVariant = DayOnSurfaceVariant,
    outline = DayOutline,
    error = Color(0xFFEF4444),
    // Backgrounds of dialogs, menus, date/time pickers and sheets: clean white, no lavender grey.
    surfaceContainerLowest = DaySurface,
    surfaceContainerLow = DaySurface,
    surfaceContainer = DaySurface,
    surfaceContainerHigh = DaySurface,
    surfaceContainerHighest = accent.light.copy(alpha = 0.10f).compositeOver(Color(0xFFF1F1F7))
)

/** Soft, round corners everywhere. extraSmall = menus and text fields, extraLarge = dialogs and sheets. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(16.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LifeXPTheme(
    darkTheme: Boolean = false, // light grey is the default look
    accent: AppAccent = AppAccent.VIOLET,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkScheme(accent) else lightScheme(accent)
    val extras = if (darkTheme) {
        ExtraColors(
            success = XPSuccess,
            warning = XPWarning,
            danger = XPDanger,
            gold = XPGold,
            cardBorder = NightOutline,
            gradientStart = accent.dark,
            gradientEnd = accent.darkPartner,
            backgroundTop = NightBgTop,
            backgroundBottom = NightBgBottom
        )
    } else {
        ExtraColors(
            success = Color(0xFF22A55B),
            warning = Color(0xFFF59E0B),
            danger = Color(0xFFEF4444),
            gold = Color(0xFFF5A524),
            cardBorder = DayOutline,
            gradientStart = accent.light,
            gradientEnd = accent.lightPartner,
            backgroundTop = DayBgTop,
            backgroundBottom = DayBgBottom
        )
    }

    CompositionLocalProvider(LocalExtraColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

private fun Color.compositeOver(background: Color): Color {
    val a = alpha
    return Color(
        red = red * a + background.red * (1f - a),
        green = green * a + background.green * (1f - a),
        blue = blue * a + background.blue * (1f - a),
        alpha = 1f
    )
}
