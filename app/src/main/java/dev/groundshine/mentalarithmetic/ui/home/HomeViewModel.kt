package dev.groundshine.mentalarithmetic.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.groundshine.mentalarithmetic.data.BestScoreRepository
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** What the main menu shows: the current settings and the High Score best for exactly those. */
data class HomeUiState(val settings: GameSettings, val bestScore: Int)

/** Combines settings and best scores, so changing settings immediately shows that combination's best. */
class HomeViewModel(
    settingsRepository: SettingsRepository,
    bestScoreRepository: BestScoreRepository,
) : ViewModel() {

    /** `null` until both sources have emitted once (normally a few milliseconds). */
    val uiState: StateFlow<HomeUiState?> =
        combine(settingsRepository.settings, bestScoreRepository.bestScores) { settings, best ->
            HomeUiState(settings, best.of(settings))
        }.stateIn(
            scope = viewModelScope,
            // Keep the upstream alive for 5s after the UI stops collecting, so a rotation doesn't
            // restart it.
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = null,
        )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            bestScoreRepository: BestScoreRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(settingsRepository, bestScoreRepository) }
        }
    }
}
