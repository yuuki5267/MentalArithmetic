package dev.groundshine.mentalarithmetic.data

/** The arithmetic a question asks for. How the numbers are generated depends on it. */
enum class Operation(
    /** Value persisted in SharedPreferences. Never change one: saved settings would silently reset. */
    internal val storedValue: String,
    /** `false` for operations announced in the UI as "coming soon": listed, but not selectable or playable. */
    val isAvailable: Boolean = true,
    /** Fewest numbers that make a real question in this operation (subtracting needs two numbers). */
    val minAmount: Int = 2,
) {
    Addition("Addition Only", minAmount = 1),
    Subtraction("Subtraction"),
    Mixed("May have negative value"),
    Multiplication("Multiplication", isAvailable = false),
    Division("Division", isAvailable = false),
    ;

    /** Allowed amount of numbers for this operation. */
    val amountRange: IntRange get() = minAmount..GameSettings.MAX_AMOUNT

    companion object {
        /** Unknown, missing or not-yet-available values fall back to [Addition]. */
        fun fromStored(value: String?): Operation =
            entries.firstOrNull { it.storedValue == value && it.isAvailable } ?: Addition
    }
}

/** The player's game configuration. Always valid: build it with [of] to clamp raw stored values. */
data class GameSettings(
    val digits: Int,
    val amount: Int,
    val operation: Operation,
) {
    init {
        require(digits in DigitsRange) { "digits $digits not in $DigitsRange" }
        require(amount in operation.amountRange) { "amount $amount not in ${operation.amountRange} for $operation" }
        require(operation.isAvailable) { "$operation is not available yet" }
    }

    companion object {
        /** Largest digit count that keeps every operation within Int range. */
        const val MAX_DIGITS = 8

        /** Most numbers a question can have (one row each on the game screen). */
        const val MAX_AMOUNT = 10

        const val DEFAULT_DIGITS = 4
        const val DEFAULT_AMOUNT = 4

        val DigitsRange = 1..MAX_DIGITS

        val Default = GameSettings(DEFAULT_DIGITS, DEFAULT_AMOUNT, Operation.Addition)

        /** Builds settings from raw stored values, clamping anything an older version may have saved. */
        fun of(digits: Int, amount: Int, storedOperation: String?): GameSettings {
            val operation = Operation.fromStored(storedOperation)
            return GameSettings(
                digits = digits.coerceIn(DigitsRange),
                amount = amount.coerceIn(operation.amountRange),
                operation = operation,
            )
        }
    }

    /** Switches operation, raising the amount if the new operation needs more numbers. */
    fun withOperation(newOperation: Operation): GameSettings =
        copy(operation = newOperation, amount = amount.coerceIn(newOperation.amountRange))
}
