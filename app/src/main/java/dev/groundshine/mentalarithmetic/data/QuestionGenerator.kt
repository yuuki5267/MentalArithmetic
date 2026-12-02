package dev.groundshine.mentalarithmetic.data

import kotlin.random.Random

/**
 * One question: the numbers to show top to bottom (negative = subtracted) and the expected answer.
 */
data class Question(val numbers: List<Int>, val answer: Int)

/**
 * Generates questions for a [GameSettings]. Pure and deterministic for a given [Random], so it's
 * unit-testable and previews/tests can pin a seed.
 *
 * Every number has exactly `digits` digits (1 digit = 1..9, 3 digits = 100..999).
 * Results stay within Int: the largest sum is MAX_AMOUNT x (10^MAX_DIGITS - 1) ≈ 1.0e9 < 2.1e9.
 */
object QuestionGenerator {

    fun generate(settings: GameSettings, random: Random = Random.Default): Question {
        val range = digitRange(settings.digits)
        fun next() = random.nextInt(range.first, range.last + 1)

        return when (settings.operation) {
            Operation.Addition -> {
                val numbers = List(settings.amount) { next() }
                Question(numbers, numbers.sum())
            }

            Operation.Subtraction -> {
                // The first number is chosen so the result is a positive `digits`-digit number:
                // first = result + everything subtracted.
                val subtracted = List(settings.amount - 1) { next() }
                val result = next()
                val first = result + subtracted.sum()
                Question(listOf(first) + subtracted.map { -it }, result)
            }

            Operation.Mixed -> {
                val numbers = List(settings.amount) { if (random.nextBoolean()) next() else -next() }
                Question(numbers, numbers.sum())
            }

            Operation.Multiplication, Operation.Division ->
                error("${settings.operation} is not available yet") // unreachable: GameSettings rejects it
        }
    }

    /** All numbers with exactly [digits] digits. */
    internal fun digitRange(digits: Int): IntRange {
        var low = 1
        repeat(digits - 1) { low *= 10 }
        return low..(low * 10 - 1)
    }
}
