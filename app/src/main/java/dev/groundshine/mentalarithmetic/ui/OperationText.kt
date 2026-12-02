package dev.groundshine.mentalarithmetic.ui

import androidx.annotation.StringRes
import dev.groundshine.mentalarithmetic.R
import dev.groundshine.mentalarithmetic.data.Operation

// User-facing text for each Operation. The enum stays free of Android resources; adding an operation means
// one enum entry plus one branch in each of these (the compiler flags any missing branch).

/** Short, translatable name, e.g. "Mixed". */
@get:StringRes
val Operation.labelRes: Int
    get() = when (this) {
        Operation.Addition -> R.string.operation_addition
        Operation.Subtraction -> R.string.operation_subtraction
        Operation.Mixed -> R.string.operation_mixed
        Operation.Multiplication -> R.string.operation_multiplication
        Operation.Division -> R.string.operation_division
    }

/** One-line explanation shown under the name. */
@get:StringRes
val Operation.descriptionRes: Int
    get() = when (this) {
        Operation.Addition -> R.string.operation_addition_desc
        Operation.Subtraction -> R.string.operation_subtraction_desc
        Operation.Mixed -> R.string.operation_mixed_desc
        Operation.Multiplication -> R.string.operation_multiplication_desc
        Operation.Division -> R.string.operation_division_desc
    }

/** Operator glyph used as the operation's icon. Not translated: math notation is universal. */
val Operation.symbol: String
    get() = when (this) {
        Operation.Addition -> "+"
        Operation.Subtraction -> "−"
        Operation.Mixed -> "±"
        Operation.Multiplication -> "×"
        Operation.Division -> "÷"
    }
