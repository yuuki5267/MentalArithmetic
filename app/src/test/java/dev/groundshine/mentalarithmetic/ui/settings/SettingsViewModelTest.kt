package dev.groundshine.mentalarithmetic.ui.settings

import dev.groundshine.mentalarithmetic.data.Operation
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
        val (viewModel, _) = viewModelWith(GameSettings(3, 5, Operation.Subtraction))
        assertEquals(GameSettings(3, 5, Operation.Subtraction), viewModel.ready.settings)
    }

    @Test
    fun `stepping saves immediately`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings(4, 4, Operation.Addition))
        viewModel.changeDigits(+1)
        viewModel.changeAmount(-1)
        assertEquals(GameSettings(5, 3, Operation.Addition), repository.settings.value)
        assertEquals(GameSettings(5, 3, Operation.Addition), viewModel.ready.settings)
    }

    @Test
    fun `steppers stop at the limits`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings(1, GameSettings.MAX_AMOUNT, Operation.Addition))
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
    fun `selecting an available operation saves it`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings.Default)
        viewModel.selectOperation(Operation.Mixed)
        assertEquals(Operation.Mixed, repository.settings.value.operation)
    }

    @Test
    fun `switching to subtraction with one number raises it to two`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings(3, 1, Operation.Addition))
        viewModel.selectOperation(Operation.Subtraction)
        assertEquals(GameSettings(3, 2, Operation.Subtraction), repository.settings.value)
        assertFalse(viewModel.ready.canDecreaseAmount)
    }

    @Test
    fun `coming-soon operations are ignored`() = runTest {
        val (viewModel, repository) = viewModelWith(GameSettings.Default)
        viewModel.selectOperation(Operation.Multiplication)
        assertEquals(Operation.Addition, repository.settings.value.operation)
        assertEquals(0, repository.updateCount)
    }
}
