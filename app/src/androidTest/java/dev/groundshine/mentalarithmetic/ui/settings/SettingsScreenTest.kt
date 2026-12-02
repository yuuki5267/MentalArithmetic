package dev.groundshine.mentalarithmetic.ui.settings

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
import dev.groundshine.mentalarithmetic.data.Operation
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.ui.theme.MentalArithmeticTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)
    private fun decrease(labelId: Int) = string(R.string.settings_decrease, string(labelId))
    private fun increase(labelId: Int) = string(R.string.settings_increase, string(labelId))

    private val digitDeltas = mutableListOf<Int>()
    private val amountDeltas = mutableListOf<Int>()
    private var selectedOperation: Operation? = null
    private var backClicks = 0

    private fun setContent(settings: GameSettings) = composeRule.setContent {
        MentalArithmeticTheme {
            SettingsScreen(
                state = SettingsUiState.Ready(settings),
                onBack = { backClicks++ },
                onDigitsChange = { digitDeltas += it },
                onAmountChange = { amountDeltas += it },
                onOperationSelect = { selectedOperation = it },
            )
        }
    }

    @Test
    fun steppersReportDeltas() {
        setContent(GameSettings(4, 4, Operation.Addition))
        composeRule.onNodeWithContentDescription(increase(R.string.settings_digits)).performClick()
        composeRule.onNodeWithContentDescription(decrease(R.string.settings_amount)).performClick()
        assertEquals(listOf(1), digitDeltas)
        assertEquals(listOf(-1), amountDeltas)
    }

    @Test
    fun steppersAreDisabledAtTheLimits() {
        setContent(GameSettings(1, GameSettings.MAX_AMOUNT, Operation.Addition))
        composeRule.onNodeWithContentDescription(decrease(R.string.settings_digits)).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(increase(R.string.settings_digits)).assertIsEnabled()
        composeRule.onNodeWithContentDescription(increase(R.string.settings_amount)).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(decrease(R.string.settings_amount)).assertIsEnabled()
    }

    @Test
    fun dropdownShowsSavedModeAndSelectsAnother() {
        setContent(GameSettings(4, 4, Operation.Mixed))
        composeRule.onNodeWithText(string(R.string.operation_mixed)).assertIsDisplayed().performClick()
        composeRule.onNode(hasText(string(R.string.operation_subtraction)) and hasClickAction()).performClick()
        assertEquals(Operation.Subtraction, selectedOperation)
    }

    @Test
    fun comingSoonModesAreListedButDisabled() {
        setContent(GameSettings.Default)
        composeRule.onNodeWithText(string(R.string.operation_addition)).performClick()
        composeRule.onNode(hasText(string(R.string.operation_multiplication), substring = true) and hasClickAction())
            .assertIsNotEnabled()
            .performClick()
        assertNull(selectedOperation)
    }

    @Test
    fun backArrowReportsClick() {
        setContent(GameSettings.Default)
        composeRule.onNode(hasContentDescription(string(R.string.action_back))).performClick()
        assertEquals(1, backClicks)
    }
}
