package dev.groundshine.mentalarithmetic.ui.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.groundshine.mentalarithmetic.data.BestScoreRepository
import dev.groundshine.mentalarithmetic.data.BestScores
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.data.PlayMode
import dev.groundshine.mentalarithmetic.data.Question
import dev.groundshine.mentalarithmetic.data.QuestionGenerator
import dev.groundshine.mentalarithmetic.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Runs a game in the [PlayMode] given by the launching Intent ([KEY_PLAY_MODE]):
 * - **Practice:** endless questions from the saved settings, 3 chances each, a session streak.
 * - **High Score:** 3 hearts for the whole run; a wrong answer costs a heart and retries the same
 *   question, a skip costs a heart; losing the last heart ends the run and saves a new best.
 *
 * All game rules live here as pure state transitions on [RoundState], driven by the mode's rules;
 * the screen only renders and forwards taps. The round is mirrored into [SavedStateHandle], so it
 * survives rotation and the system killing the app in the background.
 *
 * @param feedbackVariants how many message variants exist per [FeedbackKind] (from string-arrays).
 */
class GameViewModel(
    private val savedStateHandle: SavedStateHandle,
    settingsRepository: SettingsRepository,
    private val bestScoreRepository: BestScoreRepository,
    private val feedbackVariants: Map<FeedbackKind, Int>,
    private val random: Random = Random.Default,
) : ViewModel() {

    /** Intent extras arrive in the SavedStateHandle, so the mode survives process death too. */
    val mode: PlayMode = PlayMode.fromName(savedStateHandle[KEY_PLAY_MODE])

    private val round = MutableStateFlow<RoundState?>(null)

    /** Latest settings, so "Next" always uses what's saved now. */
    private val settings: StateFlow<GameSettings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    private val bestScores: StateFlow<BestScores> =
        bestScoreRepository.bestScores.stateIn(viewModelScope, SharingStarted.Eagerly, BestScores.None)

    val uiState: StateFlow<GameUiState> = combine(round, settings, bestScores) { round, settings, best ->
        if (round == null) GameUiState.Loading
        else GameUiState.Ready(round, mode, best = settings?.let(best::of) ?: 0)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, GameUiState.Loading)

    /** Last variant shown per kind, so the same message never appears twice in a row. */
    private val lastVariant = mutableMapOf<FeedbackKind, Int>()

    init {
        val restored = RoundStateSaver.restore(savedStateHandle)
        if (restored != null) {
            round.value = restored // a restored GameOver was already submitted: don't publish() again
        } else {
            viewModelScope.launch {
                val first = settings.filterNotNull().first()
                publish(RoundState(question = newQuestion(first)))
            }
        }
    }

    fun onDigit(digit: Int) {
        require(digit in 0..9)
        updatePlaying { round ->
            val negative = round.input.startsWith('-')
            val digits = round.input.removePrefix("-")
            when {
                digits.length >= RoundState.MAX_INPUT_DIGITS -> round
                digits == "0" -> round.copy(input = sign(negative) + digit) // no leading zeros
                else -> round.copy(input = round.input + digit)
            }
        }
    }

    fun onToggleSign() = updatePlaying { round ->
        val input = round.input
        round.copy(input = if (input.startsWith('-')) input.drop(1) else "-$input")
    }

    fun onBackspace() = updatePlaying { it.copy(input = it.input.dropLast(1)) }

    fun onCheck() = updatePlaying { round ->
        if (!round.canCheck) return@updatePlaying round
        // Long: a 10-digit entry can exceed Int; it's simply wrong then, never a crash.
        val guess = round.input.toLongOrNull()
        if (guess == round.question.answer.toLong()) {
            val streak = round.streak + 1
            return@updatePlaying round.copy(
                phase = RoundPhase.Correct,
                streak = streak,
                score = round.score + 1,
                feedback = feedback(StreakTier.of(streak).feedbackKind),
            )
        }
        val missed = round.copy(input = "", chancesLeft = round.chancesLeft - 1, wrongAttempts = round.wrongAttempts + 1)
        when {
            // Same question again, with one heart less.
            missed.chancesLeft > 0 -> missed.copy(feedback = feedback(FeedbackKind.Wrong))
            mode.heartsLastWholeRun -> missed.gameOver()
            else -> missed.copy(phase = RoundPhase.Revealed, streak = 0, feedback = feedback(FeedbackKind.OutOfChances))
        }
    }

    /** Gives up on this question: shows the answer and breaks the streak. May cost a heart. */
    fun onSkip() = updatePlaying { round ->
        val skipped = round.copy(
            input = "",
            streak = 0,
            chancesLeft = if (mode.skipCostsHeart) round.chancesLeft - 1 else round.chancesLeft,
        )
        if (mode.heartsLastWholeRun && skipped.chancesLeft == 0) skipped.gameOver()
        else skipped.copy(phase = RoundPhase.Revealed, feedback = feedback(FeedbackKind.Skipped))
    }

    /** Starts the next question after a Correct or Revealed round, keeping the run's totals. */
    fun onNext() {
        val current = round.value ?: return
        if (current.phase != RoundPhase.Correct && current.phase != RoundPhase.Revealed) return
        val settings = settings.value ?: return
        publish(
            RoundState(
                question = newQuestion(settings),
                chancesLeft = if (mode.heartsLastWholeRun) current.chancesLeft else RoundState.MAX_CHANCES,
                streak = current.streak,
                score = current.score,
            ),
        )
    }

    /** Starts a fresh run after Game Over. */
    fun onPlayAgain() {
        if (round.value?.phase != RoundPhase.GameOver) return
        val settings = settings.value ?: return
        publish(RoundState(question = newQuestion(settings)))
    }

    private fun RoundState.gameOver() = copy(chancesLeft = 0, phase = RoundPhase.GameOver, streak = 0, feedback = null)

    private fun newQuestion(settings: GameSettings): Question = QuestionGenerator.generate(settings, random)

    private inline fun updatePlaying(transform: (RoundState) -> RoundState) {
        val current = round.value ?: return
        if (!current.isPlaying) return
        val updated = transform(current)
        if (updated != current) publish(updated)
    }

    private fun publish(updated: RoundState) {
        val enteredGameOver = updated.phase == RoundPhase.GameOver && round.value?.phase != RoundPhase.GameOver
        round.value = updated
        RoundStateSaver.save(savedStateHandle, updated)
        if (enteredGameOver && mode.savesBestScore) submitScore(updated.score)
    }

    /**
     * Saves the run. "New best" comes from the repository's own atomic compare, not from the cached
     * best on screen, which could be stale (or not loaded yet) at this moment.
     */
    private fun submitScore(score: Int) {
        val settings = settings.value ?: return
        viewModelScope.launch {
            val isNewBest = bestScoreRepository.submit(settings, score)
            val current = round.value
            // Still on that Game Over screen (not already playing again): celebrate.
            if (isNewBest && current?.phase == RoundPhase.GameOver) publish(current.copy(isNewBest = true))
        }
    }

    private fun feedback(kind: FeedbackKind): Feedback {
        val count = feedbackVariants[kind]?.coerceAtLeast(1) ?: 1
        val previous = lastVariant[kind]
        var variant = random.nextInt(count)
        if (count > 1 && variant == previous) variant = (variant + 1 + random.nextInt(count - 1)) % count
        lastVariant[kind] = variant
        return Feedback(kind, variant)
    }

    private fun sign(negative: Boolean) = if (negative) "-" else ""

    companion object {
        /** Intent extra (and SavedStateHandle key) holding the [PlayMode] name. */
        const val KEY_PLAY_MODE = "playMode"

        /** Manual construction; dependencies come from AppContainer. */
        fun factory(
            settingsRepository: SettingsRepository,
            bestScoreRepository: BestScoreRepository,
            feedbackVariants: Map<FeedbackKind, Int>,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GameViewModel(createSavedStateHandle(), settingsRepository, bestScoreRepository, feedbackVariants)
            }
        }
    }
}

/**
 * Stores a [RoundState] as primitives in a [SavedStateHandle] (which is backed by a Bundle, so only
 * Bundle-friendly types). A missing or partial entry restores as `null`, starting a fresh round.
 */
internal object RoundStateSaver {
    private const val NUMBERS = "round.numbers"
    private const val ANSWER = "round.answer"
    private const val INPUT = "round.input"
    private const val CHANCES = "round.chances"
    private const val PHASE = "round.phase"
    private const val STREAK = "round.streak"
    private const val SCORE = "round.score"
    private const val NEW_BEST = "round.newBest"
    private const val FEEDBACK_KIND = "round.feedbackKind"
    private const val FEEDBACK_VARIANT = "round.feedbackVariant"
    private const val WRONG_ATTEMPTS = "round.wrongAttempts"

    fun save(handle: SavedStateHandle, round: RoundState) {
        handle[NUMBERS] = round.question.numbers.toIntArray()
        handle[ANSWER] = round.question.answer
        handle[INPUT] = round.input
        handle[CHANCES] = round.chancesLeft
        handle[PHASE] = round.phase.name
        handle[STREAK] = round.streak
        handle[SCORE] = round.score
        handle[NEW_BEST] = round.isNewBest
        handle[FEEDBACK_KIND] = round.feedback?.kind?.name
        handle[FEEDBACK_VARIANT] = round.feedback?.variant ?: 0
        handle[WRONG_ATTEMPTS] = round.wrongAttempts
    }

    fun restore(handle: SavedStateHandle): RoundState? {
        val numbers = handle.get<IntArray>(NUMBERS) ?: return null
        val answer = handle.get<Int>(ANSWER) ?: return null
        val phase = handle.get<String>(PHASE)?.let { name -> RoundPhase.entries.firstOrNull { it.name == name } }
            ?: return null
        val feedbackKind = handle.get<String>(FEEDBACK_KIND)?.let { name ->
            FeedbackKind.entries.firstOrNull { it.name == name }
        }
        return RoundState(
            question = Question(numbers.toList(), answer),
            input = handle.get<String>(INPUT).orEmpty(),
            chancesLeft = handle.get<Int>(CHANCES) ?: RoundState.MAX_CHANCES,
            phase = phase,
            streak = handle.get<Int>(STREAK) ?: 0,
            score = handle.get<Int>(SCORE) ?: 0,
            isNewBest = handle.get<Boolean>(NEW_BEST) ?: false,
            feedback = feedbackKind?.let { Feedback(it, handle.get<Int>(FEEDBACK_VARIANT) ?: 0) },
            wrongAttempts = handle.get<Int>(WRONG_ATTEMPTS) ?: 0,
        )
    }
}
