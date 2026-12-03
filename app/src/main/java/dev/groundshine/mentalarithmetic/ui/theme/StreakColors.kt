package dev.groundshine.mentalarithmetic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colours for a correct answer as the streak grows: green, then blue, then purple, the "common →
 * rare → epic" order players know from games. Coral is left out on purpose: it means "wrong" here.
 *
 * Material's [androidx.compose.material3.ColorScheme] has no slot for these, so they're an extra
 * theme value provided next to it (the documented way to extend Material in Compose). Each colour
 * keeps at least 4.5:1 contrast on [playfulRaised], the panel the feedback sits on.
 */
@Immutable
data class StreakColors(val good: Color, val great: Color, val amazing: Color)

internal val LightStreakColors = StreakColors(
    good = Color(0xFF006E2C),
    great = Color(0xFF0061A4),
    amazing = Color(0xFF8E24AA),
)

internal val DarkStreakColors = StreakColors(
    good = Color(0xFF7DDB8F),
    great = Color(0xFF9ECAFF),
    amazing = Color(0xFFF0B4FF),
)

/** Static: the value only changes with the theme, so readers don't need fine-grained tracking. */
internal val LocalStreakColors = staticCompositionLocalOf { LightStreakColors }

/** Streak colours of the current theme, read like `MaterialTheme.colorScheme`. */
val MaterialTheme.streakColors: StreakColors
    @Composable
    @ReadOnlyComposable
    get() = LocalStreakColors.current
