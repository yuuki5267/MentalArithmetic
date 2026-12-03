package dev.groundshine.mentalarithmetic.testing

import dev.groundshine.mentalarithmetic.data.BestScoreRepository
import dev.groundshine.mentalarithmetic.data.BestScores
import dev.groundshine.mentalarithmetic.data.GameSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** In-memory [BestScoreRepository] for unit tests; records every submission. */
class FakeBestScoreRepository(initial: Map<GameSettings, Int> = emptyMap()) : BestScoreRepository {

    private val best = initial.toMutableMap()
    private val state = MutableStateFlow(snapshot())

    override val bestScores: StateFlow<BestScores> = state

    val submissions = mutableListOf<Pair<GameSettings, Int>>()

    override suspend fun submit(settings: GameSettings, score: Int): Boolean {
        submissions += settings to score
        if (score <= (best[settings] ?: 0)) return false
        best[settings] = score
        state.value = snapshot()
        return true
    }

    private fun snapshot() = BestScores(best.mapKeys { (settings, _) -> BestScores.keyOf(settings) })
}
