package com.example.mentalarithmetic.data

/** How the numbers in a question are generated. */
enum class GameMode(
    /** Value persisted in SharedPreferences. Kept identical to what the Java Settings screen writes. */
    internal val storedValue: String,
) {
    AdditionOnly("Addition Only"),
    Subtraction("Subtraction"),
    MayHaveNegative("May have negative value"),
    ;

    companion object {
        /** Unknown or missing values fall back to [AdditionOnly], as the game screen does. */
        fun fromStored(value: String?): GameMode =
            entries.firstOrNull { it.storedValue == value } ?: AdditionOnly
    }
}

/** The player's game configuration. Always valid: build it with [of] to clamp raw stored values. */
data class GameSettings(
    val digits: Int,
    val amount: Int,
    val mode: GameMode,
) {
    companion object {
        /** Largest digit count that keeps every mode within Int range. */
        const val MAX_DIGITS = 8

        /** Most numbers a question can have (one row each on the game screen). */
        const val MAX_AMOUNT = 10

        const val DEFAULT_DIGITS = 4
        const val DEFAULT_AMOUNT = 4

        val DigitsRange = 1..MAX_DIGITS
        val AmountRange = 1..MAX_AMOUNT

        /** Builds settings from raw stored values, clamping anything an older version may have saved. */
        fun of(digits: Int, amount: Int, storedMode: String?) = GameSettings(
            digits = digits.coerceIn(DigitsRange),
            amount = amount.coerceIn(AmountRange),
            mode = GameMode.fromStored(storedMode),
        )
    }
}
