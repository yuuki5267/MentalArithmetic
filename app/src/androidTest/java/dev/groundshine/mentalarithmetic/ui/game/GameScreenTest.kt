package dev.groundshine.mentalarithmetic.ui.game

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.groundshine.mentalarithmetic.R
import dev.groundshine.mentalarithmetic.data.PlayMode
import dev.groundshine.mentalarithmetic.data.Question
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private val question = Question(listOf(48, 27, 9), 84)
    private val events = mutableListOf<String>()
    private val actions = GameActions(
        onDigit = { events += "digit$it" },
        onToggleSign = { events += "sign" },
        onBackspace = { events += "delete" },
        onCheck = { events += "check" },
        onSkip = { events += "skip" },
        onNext = { events += "next" },
        onPlayAgain = { events += "playAgain" },
        onBack = { events += "back" },
    )

    private fun setContent(round: RoundState, mode: PlayMode = PlayMode.Practice, best: Int = 0) = composeRule.setContent {
        MentalArithmeticTheme { GameScreen(GameUiState.Ready(round, mode, best), actions, animate = false) }
    }

    private fun key(label: String) = composeRule.onNode(hasText(label) and hasClickAction())

    @Test
    fun showsTheQuestionAsAVerticalSum() {
        setContent(RoundState(question))
        composeRule.onNodeWithText("48").assertIsDisplayed()
        composeRule.onNodeWithText("+ 27").assertIsDisplayed()
        composeRule.onNodeWithText("+ 9").assertIsDisplayed()
    }

    @Test
    fun keypadReportsEveryKey() {
        setContent(RoundState(question, input = "8"))
        key("7").performClick()
        key("0").performClick()
        composeRule.onNodeWithContentDescription(string(R.string.game_key_sign)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.game_key_delete)).performClick()
        key(string(R.string.game_check)).performClick()
        assertEquals(listOf("digit7", "digit0", "sign", "delete", "check"), events)
    }

    @Test
    fun checkIsDisabledUntilSomethingIsTyped() {
        setContent(RoundState(question))
        key(string(R.string.game_check)).assertIsNotEnabled()
    }

    @Test
    fun finishedRoundOffersNextAndLocksTheKeypad() {
        setContent(RoundState(question, input = "84", phase = RoundPhase.Correct, feedback = Feedback(FeedbackKind.Correct, 0)))
        key("7").assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.game_check)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.game_skip)).assertDoesNotExist()
        key(string(R.string.game_next)).assertIsEnabled().performClick()
        assertEquals(listOf("next"), events)
    }

    @Test
    fun revealedRoundShowsTheAnswer() {
        setContent(RoundState(question, chancesLeft = 0, phase = RoundPhase.Revealed, feedback = Feedback(FeedbackKind.OutOfChances, 0)))
        composeRule.onNode(hasContentDescription(string(R.string.game_answer_was, "84"))).assertIsDisplayed()
    }

    @Test
    fun feedbackMessageComesFromTheStringArray() {
        setContent(RoundState(question, chancesLeft = 2, feedback = Feedback(FeedbackKind.Wrong, 1)))
        val expected = composeRule.activity.resources.getStringArray(R.array.feedback_wrong)[1]
        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun everyStreakTierShowsItsOwnCompliments() {
        // Every tier's kind maps to a real, non-empty string-array (a missing one would crash here).
        val resources = composeRule.activity.resources
        StreakTier.entries.forEach { tier ->
            assertTrue(tier.name, resources.getStringArray(tier.feedbackKind.arrayRes).isNotEmpty())
        }
        setContent(
            RoundState(
                question,
                input = "84",
                phase = RoundPhase.Correct,
                streak = 11,
                feedback = Feedback(FeedbackKind.CorrectAmazing, 2),
            ),
        )
        composeRule.onNodeWithText(resources.getStringArray(R.array.feedback_correct_amazing)[2]).assertIsDisplayed()
    }

    @Test
    fun heartsAnnounceChancesLeft() {
        setContent(RoundState(question, chancesLeft = 1))
        val expected = composeRule.activity.resources.getQuantityString(R.plurals.game_chances_left, 1, 1)
        composeRule.onNode(hasContentDescription(expected)).assertIsDisplayed()
    }

    @Test
    fun practiceShowsTheStreak() {
        setContent(RoundState(question, streak = 4))
        composeRule.onNodeWithText(string(R.string.game_title_practice)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.game_streak, 4)).assertIsDisplayed()
    }

    @Test
    fun highScoreShowsTheScore() {
        setContent(RoundState(question, score = 6, streak = 2), mode = PlayMode.HighScore)
        composeRule.onNodeWithText(string(R.string.game_title_high_score)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.game_score, 6)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.game_streak, 2)).assertDoesNotExist()
    }

    @Test
    fun gameOverReplacesTheKeypadWithTheResult() {
        setContent(RoundState(question, chancesLeft = 0, phase = RoundPhase.GameOver, score = 9), PlayMode.HighScore, best = 12)
        composeRule.onNodeWithText(string(R.string.game_over)).assertIsDisplayed()
        composeRule.onNodeWithText("9").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.game_over_best, 12)).assertIsDisplayed()
        composeRule.onNode(hasContentDescription(string(R.string.game_answer_was, "84"))).assertIsDisplayed()
        key("7").assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.game_check)).assertDoesNotExist()
    }

    @Test
    fun gameOverCelebratesANewBest() {
        setContent(RoundState(question, chancesLeft = 0, phase = RoundPhase.GameOver, score = 15, isNewBest = true), PlayMode.HighScore, best = 15)
        composeRule.onNodeWithText(string(R.string.game_new_best)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.game_over)).assertDoesNotExist()
    }

    @Test
    fun gameOverButtonsReportClicks() {
        setContent(RoundState(question, chancesLeft = 0, phase = RoundPhase.GameOver, score = 3), PlayMode.HighScore)
        key(string(R.string.game_play_again)).performClick()
        key(string(R.string.game_home)).performClick()
        assertEquals(listOf("playAgain", "back"), events)
    }
}
