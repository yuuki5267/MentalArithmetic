package dev.groundshine.mentalarithmetic.ui.game

import androidx.lifecycle.SavedStateHandle
import dev.groundshine.mentalarithmetic.data.GameMode
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.testing.FakeSettingsRepository
import dev.groundshine.mentalarithmetic.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class GameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val variants = mapOf(
        FeedbackKind.Correct to 10,
        FeedbackKind.Wrong to 7,
        FeedbackKind.OutOfChances to 4,
        FeedbackKind.Skipped to 2,
    )

    private fun viewModel(
        settings: GameSettings = GameSettings(3, 3, GameMode.AdditionOnly),
        handle: SavedStateHandle = SavedStateHandle(),
        seed: Int = 1,
    ) = GameViewModel(handle, FakeSettingsRepository(settings), variants, Random(seed))

    private val GameViewModel.round get() = (uiState.value as GameUiState.Ready).round

    /** Types [value] on the keypad (with "-" via the sign key). */
    private fun GameViewModel.type(value: Long) {
        if (value < 0) onToggleSign()
        value.toString().removePrefix("-").forEach { onDigit(it.digitToInt()) }
    }

    private fun GameViewModel.answerCorrectly() { type(round.question.answer.toLong()); onCheck() }
    private fun GameViewModel.answerWrongly() { type(round.question.answer.toLong() + 1); onCheck() }

    @Test
    fun `starts with a question from the saved settings`() {
        val vm = viewModel(GameSettings(2, 5, GameMode.Subtraction))
        assertEquals(5, vm.round.question.numbers.size)
        assertEquals(RoundPhase.Playing, vm.round.phase)
        assertEquals(RoundState.MAX_CHANCES, vm.round.chancesLeft)
    }

    @Test
    fun `keypad builds the answer without leading zeros`() {
        val vm = viewModel()
        vm.onDigit(0); vm.onDigit(0); vm.onDigit(7)
        assertEquals("7", vm.round.input)
        vm.onDigit(2); vm.onBackspace()
        assertEquals("7", vm.round.input)
    }

    @Test
    fun `sign key toggles a leading minus`() {
        val vm = viewModel()
        vm.onToggleSign()
        assertEquals("-", vm.round.input)
        assertFalse("a lone minus is not an answer", vm.round.canCheck)
        vm.onDigit(4)
        assertEquals("-4", vm.round.input)
        vm.onToggleSign()
        assertEquals("4", vm.round.input)
    }

    @Test
    fun `input is capped at the longest possible answer`() {
        val vm = viewModel()
        repeat(15) { vm.onDigit(9) }
        assertEquals(RoundState.MAX_INPUT_DIGITS, vm.round.input.length)
        vm.onCheck() // 9999999999 doesn't fit in Int: must be a plain wrong answer, not a crash
        assertEquals(RoundState.MAX_CHANCES - 1, vm.round.chancesLeft)
    }

    @Test
    fun `correct answer ends the round and grows the streak`() {
        val vm = viewModel()
        vm.answerCorrectly()
        assertEquals(RoundPhase.Correct, vm.round.phase)
        assertEquals(1, vm.round.streak)
        assertEquals(FeedbackKind.Correct, vm.round.feedback?.kind)
    }

    @Test
    fun `wrong answer costs a chance, clears the input and triggers the shake`() {
        val vm = viewModel()
        vm.answerWrongly()
        assertEquals(RoundPhase.Playing, vm.round.phase)
        assertEquals(2, vm.round.chancesLeft)
        assertEquals("", vm.round.input)
        assertEquals(1, vm.round.wrongAttempts)
        assertEquals(FeedbackKind.Wrong, vm.round.feedback?.kind)
    }

    @Test
    fun `third wrong answer reveals the answer and resets the streak`() {
        val vm = viewModel()
        vm.answerCorrectly(); vm.onNext()
        repeat(3) { vm.answerWrongly() }
        assertEquals(RoundPhase.Revealed, vm.round.phase)
        assertEquals(0, vm.round.chancesLeft)
        assertEquals(0, vm.round.streak)
        assertEquals(FeedbackKind.OutOfChances, vm.round.feedback?.kind)
    }

    @Test
    fun `nothing can be typed or checked once the round is over`() {
        val vm = viewModel()
        vm.answerCorrectly()
        val finished = vm.round
        vm.onDigit(5); vm.onBackspace(); vm.onToggleSign(); vm.onCheck(); vm.onSkip()
        assertEquals(finished, vm.round)
    }

    @Test
    fun `skip reveals the answer and resets the streak`() {
        val vm = viewModel()
        vm.answerCorrectly(); vm.onNext()
        vm.onSkip()
        assertEquals(RoundPhase.Revealed, vm.round.phase)
        assertEquals(0, vm.round.streak)
        assertEquals(FeedbackKind.Skipped, vm.round.feedback?.kind)
    }

    @Test
    fun `next starts a fresh round and keeps the streak`() {
        val vm = viewModel()
        vm.answerCorrectly()
        val previous = vm.round.question
        vm.onNext()
        assertEquals(RoundPhase.Playing, vm.round.phase)
        assertEquals(RoundState.MAX_CHANCES, vm.round.chancesLeft)
        assertEquals(1, vm.round.streak)
        assertNull(vm.round.feedback)
        assertNotEquals(previous, vm.round.question)
    }

    @Test
    fun `next is ignored while still playing`() {
        val vm = viewModel()
        val question = vm.round.question
        vm.onNext()
        assertEquals(question, vm.round.question)
    }

    @Test
    fun `negative answers can be entered in mixed mode`() {
        // Find a seed whose first mixed question has a negative answer.
        val settings = GameSettings(2, 2, GameMode.MayHaveNegative)
        val seed = (0..500).first { viewModel(settings, seed = it).round.question.answer < 0 }
        val vm = viewModel(settings, seed = seed)
        vm.answerCorrectly()
        assertEquals(RoundPhase.Correct, vm.round.phase)
    }

    @Test
    fun `round survives the process being killed`() {
        val handle = SavedStateHandle()
        val first = viewModel(handle = handle)
        first.answerWrongly()
        first.onDigit(4)
        val saved = first.round

        // A new ViewModel with the same saved state, as after process death.
        val restored = viewModel(handle = handle, seed = 99)
        assertEquals(saved, restored.round)
    }

    @Test
    fun `the same feedback message never appears twice in a row`() {
        val vm = viewModel()
        var previous: Int? = null
        repeat(30) {
            vm.answerWrongly()
            val variant = vm.round.feedback!!.variant
            assertTrue(variant in 0 until variants.getValue(FeedbackKind.Wrong))
            if (vm.round.phase == RoundPhase.Playing) {
                assertNotEquals(previous, variant)
                previous = variant
            } else {
                vm.onNext(); previous = null
            }
        }
    }
}
