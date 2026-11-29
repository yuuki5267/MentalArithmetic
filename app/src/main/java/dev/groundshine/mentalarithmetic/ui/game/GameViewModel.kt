package dev.groundshine.mentalarithmetic.ui.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.data.Question
import dev.groundshine.mentalarithmetic.data.QuestionGenerator
import dev.groundshine.mentalarithmetic.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Practice mode: endless questions from the saved settings, 3 chances each, a session streak.
 *
 * All game rules live here as pure state transitions on [RoundState]; the screen only renders and
 * forwards taps. The round is mirrored into [SavedStateHandle], so it survives rotation and the
 * system killing the app in the background.
 *
 * @param feedbackVariants how many message variants exist per [FeedbackKind] (from string-arrays).
 */
class GameViewModel(
    private val savedStateHandle: SavedStateHandle,
    settingsRepository: SettingsRepository,
    private val feedbackVariants: Map<FeedbackKind, Int>,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val state = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val uiState: StateFlow<GameUiState> = state.asStateFlow()

    /** Latest settings, so "Next" always uses what's saved now. */
    private val settings: StateFlow<GameSettings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    /** Last variant shown per kind, so the same message never appears twice in a row. */
    private val lastVariant = mutableMapOf<FeedbackKind, Int>()

    init {
        val restored = RoundStateSaver.restore(savedStateHandle)
        if (restored != null) {
            state.value = GameUiState.Ready(restored)
        } else {
            viewModelScope.launch {
                val first = settings.filterNotNull().first()
                publish(RoundState(question = QuestionGenerator.generate(first, random)))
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
        when {
            guess == round.question.answer.toLong() -> round.copy(
                phase = RoundPhase.Correct,
                streak = round.streak + 1,
                feedback = feedback(FeedbackKind.Correct),
            )

            round.chancesLeft > 1 -> round.copy(
                input = "",
                chancesLeft = round.chancesLeft - 1,
                wrongAttempts = round.wrongAttempts + 1,
                feedback = feedback(FeedbackKind.Wrong),
            )

            else -> round.copy(
                input = "",
                chancesLeft = 0,
                phase = RoundPhase.Revealed,
                streak = 0,
                wrongAttempts = round.wrongAttempts + 1,
                feedback = feedback(FeedbackKind.OutOfChances),
            )
        }
    }

    /** Gives up on this question: shows the answer and breaks the streak. */
    fun onSkip() = updatePlaying { round ->
        round.copy(input = "", phase = RoundPhase.Revealed, streak = 0, feedback = feedback(FeedbackKind.Skipped))
    }

    /** Starts the next question once the current round is over, keeping the streak. */
    fun onNext() {
        val round = (state.value as? GameUiState.Ready)?.round ?: return
        if (round.isPlaying) return
        val current = settings.value ?: return
        publish(RoundState(question = QuestionGenerator.generate(current, random), streak = round.streak))
    }

    private inline fun updatePlaying(transform: (RoundState) -> RoundState) {
        val round = (state.value as? GameUiState.Ready)?.round ?: return
        if (!round.isPlaying) return
        val updated = transform(round)
        if (updated != round) publish(updated)
    }

    private fun publish(round: RoundState) {
        state.value = GameUiState.Ready(round)
        RoundStateSaver.save(savedStateHandle, round)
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
        /** Manual construction until dependency injection is added. */
        fun factory(
            repository: SettingsRepository,
            feedbackVariants: Map<FeedbackKind, Int>,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { GameViewModel(createSavedStateHandle(), repository, feedbackVariants) }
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
            feedback = feedbackKind?.let { Feedback(it, handle.get<Int>(FEEDBACK_VARIANT) ?: 0) },
            wrongAttempts = handle.get<Int>(WRONG_ATTEMPTS) ?: 0,
        )
    }
}
