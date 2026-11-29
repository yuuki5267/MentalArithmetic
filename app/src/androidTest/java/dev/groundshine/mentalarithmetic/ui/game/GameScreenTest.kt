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
import dev.groundshine.mentalarithmetic.data.Question
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme
import org.junit.Assert.assertEquals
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
    )

    private fun setContent(round: RoundState) = composeRule.setContent {
        MentalArithmeticTheme { GameScreen(GameUiState.Ready(round), actions, animate = false) }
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
    fun heartsAnnounceChancesLeft() {
        setContent(RoundState(question, chancesLeft = 1))
        val expected = composeRule.activity.resources.getQuantityString(R.plurals.game_chances_left, 1, 1)
        composeRule.onNode(hasContentDescription(expected)).assertIsDisplayed()
    }
}
