package dev.groundshine.mentalarithmetic.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

/** App type scale: the Material 3 defaults (Roboto / system font). */
internal val AppTypography = Typography()

/**
 * Tabular figures: every digit gets the same width, so numbers stacked in a column line up by
 * place value, which is what you want for a sum written out vertically.
 */
fun TextStyle.tabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")
