package dev.groundshine.mentalarithmetic.data

/**
 * How a game is played. Each mode is a set of rules the game reads, rather than `if (mode == ...)`
 * checks spread through the code, so a new mode (timed, PvP, ...) is a new entry with its own rules.
 */
enum class PlayMode(
    /**
     * `true`: hearts last the whole run and the run ends when they're gone; a wrong answer retries
     * the same question. `false`: every question starts with full hearts and the game never ends.
     */
    val heartsLastWholeRun: Boolean,
    /** Skipping a question costs a heart. */
    val skipCostsHeart: Boolean,
    /** Correct answers add to a score whose best is saved per settings combination. */
    val savesBestScore: Boolean,
) {
    /** Endless questions, 3 chances each, a streak for fun. */
    Practice(heartsLastWholeRun = false, skipCostsHeart = false, savesBestScore = false),

    /** 3 hearts for the whole run: get as many right as you can before they run out. */
    HighScore(heartsLastWholeRun = true, skipCostsHeart = true, savesBestScore = true),
    ;

    companion object {
        /** Unknown or missing values (e.g. an Intent from an older build) fall back to [Practice]. */
        fun fromName(name: String?): PlayMode = entries.firstOrNull { it.name == name } ?: Practice
    }
}
