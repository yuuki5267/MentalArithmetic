package dev.groundshine.mentalarithmetic.ui.game

import dev.groundshine.mentalarithmetic.data.Question

/** What the game screen renders. */
sealed interface GameUiState {
    /** The first question is being prepared (settings are read once, normally a few milliseconds). */
    data object Loading : GameUiState

    data class Ready(val round: RoundState) : GameUiState
}

/**
 * Where a round is. Modelled as a closed set so impossible states can't be represented: once a round
 * is [Correct] or [Revealed] there is nothing to check, so the keypad and Check simply don't apply.
 */
enum class RoundPhase {
    /** Typing and checking answers; chances may run out. */
    Playing,

    /** Answered correctly; waiting for Next. */
    Correct,

    /** Out of chances or skipped: the answer is shown; waiting for Next. */
    Revealed,
}

/** One kind of feedback message; the UI maps each to a string-array of variants. */
enum class FeedbackKind { Correct, Wrong, OutOfChances, Skipped }

/** Which message to show: a [kind] plus the index of the variant within that kind's list. */
data class Feedback(val kind: FeedbackKind, val variant: Int)

/** Full state of the current round in practice mode. */
data class RoundState(
    val question: Question,
    /** Typed answer: optional leading "-" followed by digits. */
    val input: String = "",
    val chancesLeft: Int = MAX_CHANCES,
    val phase: RoundPhase = RoundPhase.Playing,
    /** Correct answers in a row this session (kept in memory; a saved best score comes later). */
    val streak: Int = 0,
    val feedback: Feedback? = null,
    /** Increments on every wrong check; the UI shakes the answer when it changes. */
    val wrongAttempts: Int = 0,
) {
    val isPlaying: Boolean get() = phase == RoundPhase.Playing

    /** Check needs at least one digit ("-" alone isn't an answer). */
    val canCheck: Boolean get() = isPlaying && input.any(Char::isDigit)

    companion object {
        const val MAX_CHANCES = 3

        /** Longest answer the keypad accepts: the largest possible answer has 10 digits. */
        const val MAX_INPUT_DIGITS = 10
    }
}
