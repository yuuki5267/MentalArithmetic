package dev.groundshine.mentalarithmetic.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Best High Score results, one per settings combination (operation + digits + amount), so a score
 * on easy settings never competes with one on hard settings.
 */
interface BestScoreRepository {

    /** All best scores; emits on collection and after every change. */
    val bestScores: Flow<BestScores>

    /**
     * Records a finished run. Keeps the higher of [score] and the saved best, in one transaction.
     * @return `true` if [score] is a new best for [settings].
     */
    suspend fun submit(settings: GameSettings, score: Int): Boolean
}

/** Snapshot of every saved best score. */
data class BestScores(private val byKey: Map<String, Int>) {

    /** Best score for [settings], or 0 if none was set yet. */
    fun of(settings: GameSettings): Int = byKey[keyOf(settings)] ?: 0

    companion object {
        val None = BestScores(emptyMap())

        internal const val PREFIX = "best."

        /**
         * Saved key, e.g. "best.Addition Only.4.4". Built from [Operation.storedValue], which never
         * changes, so renaming an enum entry can't orphan saved scores.
         */
        internal fun keyOf(settings: GameSettings): String =
            "$PREFIX${settings.operation.storedValue}.${settings.digits}.${settings.amount}"
    }
}

/** [BestScoreRepository] backed by its own Preferences DataStore file. */
class DataStoreBestScoreRepository(private val dataStore: DataStore<Preferences>) : BestScoreRepository {

    override val bestScores: Flow<BestScores> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            BestScores(
                prefs.asMap()
                    .filterKeys { it.name.startsWith(BestScores.PREFIX) }
                    .mapNotNull { (key, value) -> (value as? Int)?.let { key.name to it } }
                    .toMap(),
            )
        }
        .distinctUntilChanged()

    override suspend fun submit(settings: GameSettings, score: Int): Boolean {
        if (score <= 0) return false
        val key = intPreferencesKey(BestScores.keyOf(settings))
        var isNewBest = false
        // Read-compare-write inside edit(): DataStore serialises edits, so two runs finishing at once
        // can't both "win" against a stale best.
        dataStore.edit { prefs ->
            isNewBest = score > (prefs[key] ?: 0)
            if (isNewBest) prefs[key] = score
        }
        return isNewBest
    }
}
