package dev.groundshine.mentalarithmetic.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

/**
 * Root theme for every Compose screen. Wrap each screen's content in it.
 *
 * @param darkTheme follows the system setting by default.
 * @param dynamicColor `true` uses colours derived from the user's wallpaper ("Material You") on
 *   Android 12+. Off by default: the playful look depends on the brand palette in
 *   [LightColors] / [DarkColors] (purple + coral), which wallpaper colours would replace.
 */
@Composable
fun MentalArithmeticTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    CompositionLocalProvider(LocalStreakColors provides if (darkTheme) DarkStreakColors else LightStreakColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
