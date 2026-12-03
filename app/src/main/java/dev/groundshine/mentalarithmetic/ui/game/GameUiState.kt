package dev.groundshine.mentalarithmetic.ui.game

import dev.groundshine.mentalarithmetic.data.PlayMode
import dev.groundshine.mentalarithmetic.data.Question

/** What the game screen renders. */
sealed interface GameUiState {
    /** The first question is being prepared (settings are read once, normally a few milliseconds). */
    data object Loading : GameUiState

    /**
     * @param best saved best score for the current settings (0 if none); only shown in modes that
     *   [save a best score][PlayMode.savesBestScore].
     */
    data class Ready(
        val round: RoundState,
        val mode: PlayMode = PlayMode.Practice,
        val best: Int = 0,
    ) : GameUiState
}

/**
 * Where a round is. Modelled as a closed set so impossible states can't be represented: once a round
 * is [Correct], [Revealed] or [GameOver] there is nothing to check, so the keypad and Check don't apply.
 */
enum class RoundPhase {
    /** Typing and checking answers; chances may run out. */
    Playing,

    /** Answered correctly; waiting for Next. */
    Correct,

    /** Out of chances or skipped: the answer is shown; waiting for Next. */
    Revealed,

    /** The run is over (all hearts lost in a mode where they last the whole run); answer shown. */
    GameOver,
}

/**
 * One kind of feedback message; the UI maps each to a string-array of variants. A correct answer has
 * one kind per [StreakTier], so the compliments get bigger as the streak grows.
 */
enum class FeedbackKind { Correct, CorrectGreat, CorrectAmazing, Wrong, OutOfChances, Skipped }

/**
 * How hot the current streak is. Drives the wording and colour of a correct answer.
 *
 * @param minStreak the streak (including the answer just given) at which this tier starts.
 */
enum class StreakTier(val minStreak: Int, val feedbackKind: FeedbackKind) {
    Good(1, FeedbackKind.Correct),
    Great(6, FeedbackKind.CorrectGreat),
    Amazing(11, FeedbackKind.CorrectAmazing),
    ;

    companion object {
        /** The highest tier [streak] has reached; [Good] for anything below the first threshold. */
        fun of(streak: Int): StreakTier = entries.lastOrNull { streak >= it.minStreak } ?: Good

        /** The tier a correct-answer [kind] belongs to, or null for other kinds of feedback. */
        fun of(kind: FeedbackKind): StreakTier? = entries.firstOrNull { it.feedbackKind == kind }
    }
}

/** Which message to show: a [kind] plus the index of the variant within that kind's list. */
data class Feedback(val kind: FeedbackKind, val variant: Int)

/** Full state of the current question plus the running totals of the session or run. */
data class RoundState(
    val question: Question,
    /** Typed answer: optional leading "-" followed by digits. */
    val input: String = "",
    /** Hearts left: for this question (Practice) or for the whole run (High Score). */
    val chancesLeft: Int = MAX_CHANCES,
    val phase: RoundPhase = RoundPhase.Playing,
    /**
     * Questions solved in a row; running out of chances or skipping resets it (a wrong attempt that
     * still leaves a heart doesn't). Shown in Practice; sets the [StreakTier] in both modes.
     */
    val streak: Int = 0,
    /** Correct answers this run; never reset until a new run. Shown in High Score. */
    val score: Int = 0,
    /** Set once the finished run's [score] was saved as a new best. */
    val isNewBest: Boolean = false,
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
