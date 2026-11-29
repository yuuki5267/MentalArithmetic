package dev.groundshine.mentalarithmetic.ui

import androidx.annotation.StringRes
import dev.groundshine.mentalarithmetic.R
import dev.groundshine.mentalarithmetic.data.GameMode

// User-facing text for each GameMode. The enum stays free of Android resources; adding a mode means
// one enum entry plus one branch in each of these (the compiler flags any missing branch).

/** Short, translatable name, e.g. "Mixed". */
@get:StringRes
val GameMode.labelRes: Int
    get() = when (this) {
        GameMode.AdditionOnly -> R.string.game_mode_addition
        GameMode.Subtraction -> R.string.game_mode_subtraction
        GameMode.MayHaveNegative -> R.string.game_mode_mixed
        GameMode.Multiplication -> R.string.game_mode_multiplication
        GameMode.Division -> R.string.game_mode_division
    }

/** One-line explanation shown under the name. */
@get:StringRes
val GameMode.descriptionRes: Int
    get() = when (this) {
        GameMode.AdditionOnly -> R.string.game_mode_addition_desc
        GameMode.Subtraction -> R.string.game_mode_subtraction_desc
        GameMode.MayHaveNegative -> R.string.game_mode_mixed_desc
        GameMode.Multiplication -> R.string.game_mode_multiplication_desc
        GameMode.Division -> R.string.game_mode_division_desc
    }

/** Operator glyph used as the mode's icon. Not translated: math notation is universal. */
val GameMode.symbol: String
    get() = when (this) {
        GameMode.AdditionOnly -> "+"
        GameMode.Subtraction -> "−"
        GameMode.MayHaveNegative -> "±"
        GameMode.Multiplication -> "×"
        GameMode.Division -> "÷"
    }
