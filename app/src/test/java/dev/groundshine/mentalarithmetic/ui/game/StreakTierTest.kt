package dev.groundshine.mentalarithmetic.ui.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreakTierTest {

    @Test
    fun `tiers start at 1, 6 and 11`() {
        assertEquals(StreakTier.Good, StreakTier.of(0))
        assertEquals(StreakTier.Good, StreakTier.of(1))
        assertEquals(StreakTier.Good, StreakTier.of(5))
        assertEquals(StreakTier.Great, StreakTier.of(6))
        assertEquals(StreakTier.Great, StreakTier.of(10))
        assertEquals(StreakTier.Amazing, StreakTier.of(11))
        assertEquals(StreakTier.Amazing, StreakTier.of(500))
    }

    @Test
    fun `each tier has its own correct-answer messages`() {
        StreakTier.entries.forEach { assertEquals(it, StreakTier.of(it.feedbackKind)) }
        assertEquals(StreakTier.entries.size, StreakTier.entries.map { it.feedbackKind }.distinct().size)
        assertNull(StreakTier.of(FeedbackKind.Wrong))
    }
}
