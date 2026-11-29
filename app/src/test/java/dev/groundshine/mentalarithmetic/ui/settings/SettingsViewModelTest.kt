package dev.groundshine.mentalarithmetic.ui.settings

import dev.groundshine.mentalarithmetic.data.GameMode
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.testing.FakeSettingsRepository
import dev.groundshine.mentalarithmetic.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun TestScope.viewModelWith(initial: GameSettings): Pair<SettingsViewModel, FakeSettingsRepository> {
        val repository = FakeSettingsRepository(initial)
        val viewModel = SettingsViewModel(repository)
        // uiState only runs while collected (WhileSubscribed), like a screen being visible.
        // Unconfined: the collector starts eagerly instead of waiting for the test scheduler.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel to repository
    }

    private val SettingsViewModel.ready get() = uiState.value as SettingsUiState.Ready

    @Test
    fun `exposes the saved settings`() = runTest {
        val (viewModel, _) = viewModelWith(GameSettings(3, 5, GameMode.Subtraction))
        assertEquals(GameSettings(3, 5, GameMode.Subtraction), viewModel.ready.settings)
    }

    @Test
    fun `stepping saves immediately`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings(4, 4, GameMode.AdditionOnly))
        viewModel.changeDigits(+1)
        viewModel.changeAmount(-1)
        assertEquals(GameSettings(5, 3, GameMode.AdditionOnly), repository.settings.value)
        assertEquals(GameSettings(5, 3, GameMode.AdditionOnly), viewModel.ready.settings)
    }

    @Test
    fun `steppers stop at the limits`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings(1, GameSettings.MAX_AMOUNT, GameMode.AdditionOnly))
        assertFalse(viewModel.ready.canDecreaseDigits)
        assertFalse(viewModel.ready.canIncreaseAmount)
        assertTrue(viewModel.ready.canIncreaseDigits)
        assertTrue(viewModel.ready.canDecreaseAmount)

        viewModel.changeDigits(-1)
        viewModel.changeAmount(+1)
        assertEquals(1, repository.settings.value.digits)
        assertEquals(GameSettings.MAX_AMOUNT, repository.settings.value.amount)
    }

    @Test
    fun `selecting an available mode saves it`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings.Default)
        viewModel.selectMode(GameMode.MayHaveNegative)
        assertEquals(GameMode.MayHaveNegative, repository.settings.value.mode)
    }

    @Test
    fun `switching to subtraction with one number raises it to two`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings(3, 1, GameMode.AdditionOnly))
        viewModel.selectMode(GameMode.Subtraction)
        assertEquals(GameSettings(3, 2, GameMode.Subtraction), repository.settings.value)
        assertFalse(viewModel.ready.canDecreaseAmount)
    }

    @Test
    fun `coming-soon modes are ignored`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings.Default)
        viewModel.selectMode(GameMode.Multiplication)
        assertEquals(GameMode.AdditionOnly, repository.settings.value.mode)
        assertEquals(0, repository.updateCount)
    }
}
