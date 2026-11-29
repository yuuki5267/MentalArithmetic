package dev.groundshine.mentalarithmetic.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// Surface colours of the "playful pastel" style, derived from theme roles so dark mode follows.

/** Screen background: a pastel wash of the brand colour. */
val ColorScheme.playfulBackground: Color
    get() = lerp(surface, primaryContainer, 0.75f)

/**
 * Chips, cards and secondary buttons that sit slightly above [playfulBackground]: white on the light
 * pastel, a lighter purple wash on the dark one (pure dark surfaces look like holes there).
 */
val ColorScheme.playfulRaised: Color
    get() {
        val background = playfulBackground
        return if (background.luminance() > 0.5f) surfaceContainerLowest else lerp(background, Color.White, 0.14f)
    }
