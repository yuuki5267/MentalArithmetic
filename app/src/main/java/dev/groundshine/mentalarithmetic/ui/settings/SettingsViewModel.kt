package dev.groundshine.mentalarithmetic.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.groundshine.mentalarithmetic.data.Operation
import dev.groundshine.mentalarithmetic.data.GameSettings
import dev.groundshine.mentalarithmetic.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the Settings screen renders. */
sealed interface SettingsUiState {
    /** Settings are being read for the first time (normally a few milliseconds). */
    data object Loading : SettingsUiState

    data class Ready(val settings: GameSettings) : SettingsUiState {
        val canDecreaseDigits get() = settings.digits > GameSettings.DigitsRange.first
        val canIncreaseDigits get() = settings.digits < GameSettings.DigitsRange.last
        val canDecreaseAmount get() = settings.amount > settings.operation.amountRange.first
        val canIncreaseAmount get() = settings.amount < settings.operation.amountRange.last
    }
}

/**
 * Holds the Settings screen state and saves every change immediately.
 *
 * The repository is the single source of truth: the UI state is derived from its Flow, so a save
 * shows up on this screen and on the main menu through the same path. Saves run in
 * [viewModelScope], which survives rotation and is cancelled only when the screen is finished.
 */
class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = repository.settings
        .map<GameSettings, SettingsUiState> { SettingsUiState.Ready(it) }
        .stateIn(
            scope = viewModelScope,
            // Keep the upstream alive for 5s after the UI stops collecting, so a rotation
            // doesn't restart it.
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = SettingsUiState.Loading,
        )

    fun changeDigits(delta: Int) = save { it.copy(digits = (it.digits + delta).coerceIn(GameSettings.DigitsRange)) }

    fun changeAmount(delta: Int) = save { it.copy(amount = (it.amount + delta).coerceIn(it.operation.amountRange)) }

    fun selectOperation(operation: Operation) {
        if (!operation.isAvailable) return // "coming soon" entries are visible but can't be chosen
        save { it.withOperation(operation) } // e.g. 1 number + Subtraction becomes 2 numbers
    }

    private fun save(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch { repository.update(transform) }
    }

    companion object {
        /** Manual construction until dependency injection is added (step 6). */
        fun factory(repository: SettingsRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(repository) }
        }
    }
}
