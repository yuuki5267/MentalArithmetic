package dev.groundshine.mentalarithmetic.data

/** How the numbers in a question are generated. */
enum class GameMode(
    /** Value persisted in SharedPreferences. Never change one: saved settings would silently reset. */
    internal val storedValue: String,
    /** `false` for modes announced in the UI as "coming soon": listed, but not selectable or playable. */
    val isAvailable: Boolean = true,
    /** Fewest numbers that make a real question in this mode (subtracting needs two numbers). */
    val minAmount: Int = 2,
) {
    AdditionOnly("Addition Only", minAmount = 1),
    Subtraction("Subtraction"),
    MayHaveNegative("May have negative value"),
    Multiplication("Multiplication", isAvailable = false),
    Division("Division", isAvailable = false),
    ;

    /** Allowed amount of numbers for this mode. */
    val amountRange: IntRange get() = minAmount..GameSettings.MAX_AMOUNT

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
        require(amount in mode.amountRange) { "amount $amount not in ${mode.amountRange} for $mode" }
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

        val Default = GameSettings(DEFAULT_DIGITS, DEFAULT_AMOUNT, GameMode.AdditionOnly)

        /** Builds settings from raw stored values, clamping anything an older version may have saved. */
        fun of(digits: Int, amount: Int, storedMode: String?): GameSettings {
            val mode = GameMode.fromStored(storedMode)
            return GameSettings(
                digits = digits.coerceIn(DigitsRange),
                amount = amount.coerceIn(mode.amountRange),
                mode = mode,
            )
        }
    }

    /** Switches mode, raising the amount if the new mode needs more numbers. */
    fun withMode(newMode: GameMode): GameSettings =
        copy(mode = newMode, amount = amount.coerceIn(newMode.amountRange))
}
