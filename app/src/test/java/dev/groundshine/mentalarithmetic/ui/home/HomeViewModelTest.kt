package dev.groundshine.mentalarithmetic.ui.home

import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.data.Operation
import dev.groundshine.mentalarithmetic.testing.FakeBestScoreRepository
import dev.groundshine.mentalarithmetic.testing.FakeSettingsRepository
import dev.groundshine.mentalarithmetic.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val easy = GameSettings(2, 3, Operation.Addition)

    @Test
    fun `shows the best score for exactly the current settings`() = runTest {
        val settings = FakeSettingsRepository(easy)
        val viewModel = HomeViewModel(settings, FakeBestScoreRepository(mapOf(easy to 14)))
        // WhileSubscribed: the state only flows while someone collects, like the screen does.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(HomeUiState(easy, bestScore = 14), viewModel.uiState.value)

        settings.update { it.copy(digits = 5) }
        assertEquals(HomeUiState(easy.copy(digits = 5), bestScore = 0), viewModel.uiState.value)
    }

    @Test
    fun `a new best shows up without leaving the screen`() = runTest {
        val scores = FakeBestScoreRepository()
        val viewModel = HomeViewModel(FakeSettingsRepository(easy), scores)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        scores.submit(easy, 8)
        assertEquals(8, viewModel.uiState.value?.bestScore)
    }
}
