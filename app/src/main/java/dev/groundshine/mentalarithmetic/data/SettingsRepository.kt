package dev.groundshine.mentalarithmetic.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Source of the player's [GameSettings]. An interface so ViewModels can be tested with a fake. */
interface SettingsRepository {

    /** Emits the current settings on collection, then again whenever they change. */
    val settings: Flow<GameSettings>

    /** Atomically replaces the settings with `transform(current)`. */
    suspend fun update(transform: (GameSettings) -> GameSettings)
}

/**
 * [SettingsRepository] backed by Preferences DataStore. DataStore does all disk work off the main
 * thread and runs each [update] as a transaction, so concurrent updates can't overwrite each other.
 */
class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<GameSettings> = dataStore.data
        // A failed read shows the defaults rather than crashing; anything else is a real bug.
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map(::toSettings)
        .distinctUntilChanged()

    override suspend fun update(transform: (GameSettings) -> GameSettings) {
        dataStore.edit { prefs ->
            val updated = transform(toSettings(prefs))
            prefs[Keys.DIGITS] = updated.digits
            prefs[Keys.AMOUNT] = updated.amount
            prefs[Keys.OPERATION] = updated.operation.storedValue
        }
    }

    private fun toSettings(prefs: Preferences): GameSettings = GameSettings.of(
        digits = prefs[Keys.DIGITS] ?: GameSettings.DEFAULT_DIGITS,
        amount = prefs[Keys.AMOUNT] ?: GameSettings.DEFAULT_AMOUNT,
        storedOperation = prefs[Keys.OPERATION],
    )

    /**
     * Key names are what is saved on the device, carried over unchanged from the SharedPreferences
     * version by the migration. Renaming one would reset that setting for existing players.
     */
    internal object Keys {
        val DIGITS = intPreferencesKey("text_digit")
        val AMOUNT = intPreferencesKey("totalnumber")
        val OPERATION = stringPreferencesKey("gamemode")
    }
}
