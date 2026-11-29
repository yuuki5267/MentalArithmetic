package com.example.mentalarithmetic.ui

import androidx.annotation.StringRes
import com.example.mentalarithmetic.R
import com.example.mentalarithmetic.data.GameMode

/** User-facing (translatable) name of a [GameMode]. The enum stays free of Android resources. */
@get:StringRes
val GameMode.labelRes: Int
    get() = when (this) {
        GameMode.AdditionOnly -> R.string.game_mode_addition
        GameMode.Subtraction -> R.string.game_mode_subtraction
        GameMode.MayHaveNegative -> R.string.game_mode_negative
    }
