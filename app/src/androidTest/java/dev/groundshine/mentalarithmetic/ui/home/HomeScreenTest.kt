package dev.groundshine.mentalarithmetic.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.groundshine.mentalarithmetic.R
import dev.groundshine.mentalarithmetic.data.Operation
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun setContent(
        settings: GameSettings? = GameSettings(4, 1, Operation.Addition),
        bestScore: Int? = 0,
        onPractice: () -> Unit = {},
        onHighScore: () -> Unit = {},
        onSettings: () -> Unit = {},
    ) = composeRule.setContent {
        MentalArithmeticTheme {
            HomeScreen(
                settings = settings,
                bestScore = bestScore,
                onPracticeClick = onPractice,
                onHighScoreClick = onHighScore,
                onSettingsClick = onSettings,
                animate = false,
            )
        }
    }

    @Test
    fun practiceButtonReportsClick() {
        var clicks = 0
        setContent(onPractice = { clicks++ })
        composeRule.onNodeWithText(string(R.string.home_practice)).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun settingsButtonReportsClick() {
        var clicks = 0
        setContent(onSettings = { clicks++ })
        composeRule.onNodeWithText(string(R.string.home_settings)).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun chipsShowCurrentSettingsWithPlurals() {
        setContent()
        composeRule.onNodeWithText("4 digits").assertIsDisplayed()
        composeRule.onNodeWithText("1 number").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.operation_addition)).assertIsDisplayed()
    }

    @Test
    fun chipsAreOneAccessibleSummary() {
        setContent()
        val expected = string(
            R.string.home_current_settings_a11y,
            "4 digits",
            "1 number",
            string(R.string.operation_addition),
        )
        composeRule.onNode(hasContentDescription(expected)).assertIsDisplayed()
    }

    @Test
    fun chipsHiddenWhileLoading() {
        setContent(settings = null)
        composeRule.onNodeWithText("4 digits").assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.home_practice)).assertIsDisplayed()
    }

    @Test
    fun highScoreButtonReportsClick() {
        var clicks = 0
        setContent(onHighScore = { clicks++ })
        composeRule.onNodeWithText(string(R.string.home_high_score)).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun highScoreButtonShowsTheBestForTheseSettings() {
        setContent(bestScore = 23)
        composeRule.onNodeWithText(string(R.string.home_best, 23)).assertIsDisplayed()
    }

    @Test
    fun highScoreButtonInvitesAFirstScore() {
        setContent(bestScore = 0)
        composeRule.onNodeWithText(string(R.string.home_no_best)).assertIsDisplayed()
    }
}
