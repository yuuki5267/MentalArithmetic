package dev.groundshine.mentalarithmetic.ui.game

import androidx.lifecycle.SavedStateHandle
import dev.groundshine.mentalarithmetic.data.Operation
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.data.PlayMode
import dev.groundshine.mentalarithmetic.testing.FakeBestScoreRepository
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
        FeedbackKind.CorrectGreat to 10,
        FeedbackKind.CorrectAmazing to 10,
        FeedbackKind.Wrong to 7,
        FeedbackKind.OutOfChances to 4,
        FeedbackKind.Skipped to 2,
    )

    private val bestScores = FakeBestScoreRepository()

    private fun viewModel(
        settings: GameSettings = GameSettings(3, 3, Operation.Addition),
        handle: SavedStateHandle = SavedStateHandle(),
        seed: Int = 1,
        mode: PlayMode? = null,
        best: FakeBestScoreRepository = bestScores,
    ): GameViewModel {
        if (mode != null) handle[GameViewModel.KEY_PLAY_MODE] = mode.name // as the launching Intent would
        return GameViewModel(handle, FakeSettingsRepository(settings), best, variants, Random(seed))
    }

    private val GameViewModel.ready get() = uiState.value as GameUiState.Ready
    private val GameViewModel.round get() = ready.round

    /** Types [value] on the keypad (with "-" via the sign key). */
    private fun GameViewModel.type(value: Long) {
        if (value < 0) onToggleSign()
        value.toString().removePrefix("-").forEach { onDigit(it.digitToInt()) }
    }

    private fun GameViewModel.answerCorrectly() { type(round.question.answer.toLong()); onCheck() }
    private fun GameViewModel.answerWrongly() { type(round.question.answer.toLong() + 1); onCheck() }

    @Test
    fun `starts with a question from the saved settings`() {
        val vm = viewModel(GameSettings(2, 5, Operation.Subtraction))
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

    /** Answers [count] questions correctly, returning the feedback kind of each. */
    private fun GameViewModel.solve(count: Int): List<FeedbackKind?> = List(count) {
        answerCorrectly()
        round.feedback?.kind.also { onNext() }
    }

    @Test
    fun `compliments grow with the streak`() {
        val kinds = viewModel().solve(12)
        assertEquals(List(5) { FeedbackKind.Correct }, kinds.subList(0, 5))
        assertEquals(List(5) { FeedbackKind.CorrectGreat }, kinds.subList(5, 10))
        assertEquals(List(2) { FeedbackKind.CorrectAmazing }, kinds.subList(10, 12))
    }

    @Test
    fun `compliments grow in High Score too`() {
        val kinds = viewModel(mode = PlayMode.HighScore).solve(11)
        assertEquals(FeedbackKind.CorrectGreat, kinds[5])
        assertEquals(FeedbackKind.CorrectAmazing, kinds[10])
    }

    @Test
    fun `a fixed typo keeps the tier, a skip drops back to the first`() {
        val vm = viewModel()
        vm.solve(6)
        vm.answerWrongly() // a heart is left: the streak survives
        vm.answerCorrectly()
        assertEquals(7, vm.round.streak)
        assertEquals(FeedbackKind.CorrectGreat, vm.round.feedback?.kind)

        vm.onNext(); vm.onSkip(); vm.onNext()
        vm.answerCorrectly()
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
    fun `negative answers can be entered in Mixed`() {
        // Find a seed whose first mixed question has a negative answer.
        val settings = GameSettings(2, 2, Operation.Mixed)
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

    // ------------------------------------------------------------------ play modes

    private val settings = GameSettings(3, 3, Operation.Addition)

    private fun highScore(best: FakeBestScoreRepository = bestScores, handle: SavedStateHandle = SavedStateHandle()) =
        viewModel(settings, handle = handle, mode = PlayMode.HighScore, best = best)

    /** Plays [correct] questions right, then loses every heart. */
    private fun GameViewModel.playRun(correct: Int) {
        repeat(correct) { answerCorrectly(); onNext() }
        while (round.isPlaying) answerWrongly()
    }

    @Test
    fun `practice is the mode when the Intent names none`() {
        assertEquals(PlayMode.Practice, viewModel().mode)
        assertEquals(PlayMode.Practice, viewModel(mode = PlayMode.Practice).ready.mode)
    }

    @Test
    fun `practice never ends and skipping is free`() {
        val vm = viewModel(mode = PlayMode.Practice)
        vm.onSkip()
        assertEquals(RoundState.MAX_CHANCES, vm.round.chancesLeft)
        vm.onNext()
        repeat(3) { vm.answerWrongly() }
        assertEquals(RoundPhase.Revealed, vm.round.phase)
        vm.onNext()
        assertEquals("hearts refill every question", RoundState.MAX_CHANCES, vm.round.chancesLeft)
        assertTrue(bestScores.submissions.isEmpty())
    }

    @Test
    fun `high score - a wrong answer costs a heart and retries the same question`() {
        val vm = highScore()
        val question = vm.round.question
        vm.answerWrongly()
        assertEquals(RoundPhase.Playing, vm.round.phase)
        assertEquals(question, vm.round.question)
        assertEquals(RoundState.MAX_CHANCES - 1, vm.round.chancesLeft)
    }

    @Test
    fun `high score - hearts and score carry over to the next question`() {
        val vm = highScore()
        vm.answerWrongly()
        vm.answerCorrectly()
        vm.onNext()
        assertEquals(RoundState.MAX_CHANCES - 1, vm.round.chancesLeft)
        assertEquals(1, vm.round.score)
        assertEquals(RoundPhase.Playing, vm.round.phase)
    }

    @Test
    fun `high score - losing the last heart ends the run and saves a new best`() {
        val vm = highScore()
        vm.playRun(correct = 4)
        assertEquals(RoundPhase.GameOver, vm.round.phase)
        assertEquals(0, vm.round.chancesLeft)
        assertEquals(4, vm.round.score)
        assertEquals(listOf(settings to 4), bestScores.submissions)
        assertTrue(vm.round.isNewBest)
        assertEquals("best on screen follows the save", 4, vm.ready.best)
    }

    @Test
    fun `high score - a run below the saved best is not a new best`() {
        val vm = highScore(best = FakeBestScoreRepository(mapOf(settings to 10)))
        assertEquals(10, vm.ready.best)
        vm.playRun(correct = 3)
        assertEquals(RoundPhase.GameOver, vm.round.phase)
        assertFalse(vm.round.isNewBest)
        assertEquals(10, vm.ready.best)
    }

    @Test
    fun `high score - a run with no correct answers is never a best`() {
        val vm = highScore()
        vm.playRun(correct = 0)
        assertEquals(RoundPhase.GameOver, vm.round.phase)
        assertFalse(vm.round.isNewBest)
    }

    @Test
    fun `high score - skip costs a heart and ends the run on the last one`() {
        val vm = highScore()
        vm.onSkip()
        assertEquals(RoundPhase.Revealed, vm.round.phase)
        assertEquals(2, vm.round.chancesLeft)
        vm.onNext(); vm.onSkip(); vm.onNext()
        vm.onSkip()
        assertEquals(RoundPhase.GameOver, vm.round.phase)
    }

    @Test
    fun `high score - nothing but play again works after game over`() {
        val vm = highScore()
        vm.playRun(correct = 2)
        val over = vm.round
        vm.onDigit(1); vm.onCheck(); vm.onSkip(); vm.onNext()
        assertEquals(over, vm.round)

        vm.onPlayAgain()
        assertEquals(RoundPhase.Playing, vm.round.phase)
        assertEquals(RoundState.MAX_CHANCES, vm.round.chancesLeft)
        assertEquals(0, vm.round.score)
        assertFalse(vm.round.isNewBest)
    }

    @Test
    fun `high score - play again is ignored while a run is going`() {
        val vm = highScore()
        vm.answerCorrectly()
        val before = vm.round
        vm.onPlayAgain()
        assertEquals(before, vm.round)
    }

    @Test
    fun `high score - a restored game over is not submitted twice`() {
        val handle = SavedStateHandle()
        highScore(handle = handle).playRun(correct = 5)
        assertEquals(1, bestScores.submissions.size)

        val restored = highScore(handle = handle)
        assertEquals(RoundPhase.GameOver, restored.round.phase)
        assertEquals(5, restored.round.score)
        assertTrue(restored.round.isNewBest)
        assertEquals(1, bestScores.submissions.size)
    }
}
