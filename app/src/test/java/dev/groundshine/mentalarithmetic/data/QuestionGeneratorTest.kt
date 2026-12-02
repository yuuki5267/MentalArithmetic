package dev.groundshine.mentalarithmetic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.absoluteValue
import kotlin.random.Random

class QuestionGeneratorTest {

    private val availableOperations = Operation.entries.filter { it.isAvailable }

    /** Every combination of settings, each tried with several seeds. */
    private fun allQuestions() = sequence {
        for (operation in availableOperations) for (digits in GameSettings.DigitsRange) for (amount in operation.amountRange) {
            val settings = GameSettings(digits, amount, operation)
            repeat(20) { seed -> yield(settings to QuestionGenerator.generate(settings, Random(seed))) }
        }
    }

    @Test
    fun `digit range is exact`() {
        assertEquals(1..9, QuestionGenerator.digitRange(1))
        assertEquals(100..999, QuestionGenerator.digitRange(3))
        assertEquals(10_000_000..99_999_999, QuestionGenerator.digitRange(8))
    }

    @Test
    fun `question has the requested amount of numbers`() {
        allQuestions().forEach { (settings, question) -> assertEquals(settings.amount, question.numbers.size) }
    }

    @Test
    fun `answer is the sum of the shown numbers`() {
        allQuestions().forEach { (_, question) -> assertEquals(question.numbers.sum(), question.answer) }
    }

    @Test
    fun `addition and mixed numbers have exactly the requested digits`() {
        allQuestions()
            .filter { (s, _) -> s.operation != Operation.Subtraction }
            .forEach { (s, q) ->
                val range = QuestionGenerator.digitRange(s.digits)
                q.numbers.forEach { assertTrue("$it for $s", it.absoluteValue in range) }
            }
    }

    @Test
    fun `addition never shows negative numbers`() {
        allQuestions()
            .filter { (s, _) -> s.operation == Operation.Addition }
            .forEach { (_, q) -> assertTrue(q.numbers.all { it > 0 }) }
    }

    @Test
    fun `subtraction subtracts digit-sized numbers and the answer is positive with the requested digits`() {
        allQuestions()
            .filter { (s, _) -> s.operation == Operation.Subtraction }
            .forEach { (s, q) ->
                val range = QuestionGenerator.digitRange(s.digits)
                assertTrue(q.numbers.first() > 0)
                q.numbers.drop(1).forEach { assertTrue("$it for $s", it < 0 && -it in range) }
                assertTrue("${q.answer} for $s", q.answer in range)
            }
    }

    @Test
    fun `mixed operation produces both signs over many questions`() {
        val numbers = (0 until 200).flatMap {
            QuestionGenerator.generate(GameSettings(2, 10, Operation.Mixed), Random(it)).numbers
        }
        assertTrue(numbers.any { it > 0 })
        assertTrue(numbers.any { it < 0 })
    }

    @Test
    fun `same seed gives the same question`() {
        val settings = GameSettings(4, 5, Operation.Mixed)
        assertEquals(
            QuestionGenerator.generate(settings, Random(42)),
            QuestionGenerator.generate(settings, Random(42)),
        )
    }
}
