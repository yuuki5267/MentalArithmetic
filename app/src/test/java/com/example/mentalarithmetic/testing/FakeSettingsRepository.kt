package com.example.mentalarithmetic.testing

import com.example.mentalarithmetic.data.GameSettings
import com.example.mentalarithmetic.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** In-memory [SettingsRepository] for unit tests. */
class FakeSettingsRepository(initial: GameSettings = GameSettings.Default) : SettingsRepository {

    private val state = MutableStateFlow(initial)

    override val settings: StateFlow<GameSettings> = state

    var updateCount = 0
        private set

    override suspend fun update(transform: (GameSettings) -> GameSettings) {
        updateCount++
        state.update(transform)
    }
}
