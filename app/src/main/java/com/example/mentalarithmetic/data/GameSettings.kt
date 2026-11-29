package com.example.mentalarithmetic.data

/** How the numbers in a question are generated. */
enum class GameMode(
    /** Value persisted in SharedPreferences. Never change one: saved settings would silently reset. */
    internal val storedValue: String,
    /** `false` for modes announced in the UI as "coming soon": listed, but not selectable or playable. */
    val isAvailable: Boolean = true,
) {
    AdditionOnly("Addition Only"),
    Subtraction("Subtraction"),
    MayHaveNegative("May have negative value"),
    Multiplication("Multiplication", isAvailable = false),
    Division("Division", isAvailable = false),
    ;

    companion object {
        /** Unknown, missing or not-yet-available values fall back to [AdditionOnly]. */
        fun fromStored(value: String?): GameMode =
            entries.firstOrNull { it.storedValue == value && it.isAvailable } ?: AdditionOnly
    }
}

/** The player's game configuration. Always valid: build it with [of] to clamp raw stored values. */
data class GameSettings(
    val digits: Int,
    val amount: Int,
    val mode: GameMode,
) {
    init {
        require(digits in DigitsRange) { "digits $digits not in $DigitsRange" }
        require(amount in AmountRange) { "amount $amount not in $AmountRange" }
        require(mode.isAvailable) { "$mode is not available yet" }
    }

    companion object {
        /** Largest digit count that keeps every mode within Int range. */
        const val MAX_DIGITS = 8

        /** Most numbers a question can have (one row each on the game screen). */
        const val MAX_AMOUNT = 10

        const val DEFAULT_DIGITS = 4
        const val DEFAULT_AMOUNT = 4

        val DigitsRange = 1..MAX_DIGITS
        val AmountRange = 1..MAX_AMOUNT

        val Default = GameSettings(DEFAULT_DIGITS, DEFAULT_AMOUNT, GameMode.AdditionOnly)

        /** Builds settings from raw stored values, clamping anything an older version may have saved. */
        fun of(digits: Int, amount: Int, storedMode: String?) = GameSettings(
            digits = digits.coerceIn(DigitsRange),
            amount = amount.coerceIn(AmountRange),
            mode = GameMode.fromStored(storedMode),
        )
    }
}
