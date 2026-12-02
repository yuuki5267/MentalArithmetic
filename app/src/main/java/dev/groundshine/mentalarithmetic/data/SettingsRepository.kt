package dev.groundshine.mentalarithmetic.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Source of the player's [GameSettings]. An interface so ViewModels can be tested with a fake. */
interface SettingsRepository {

    /** Emits the current settings on collection, then again whenever they change. */
    val settings: Flow<GameSettings>

    /** Atomically replaces the settings with `transform(current)`. */
    suspend fun update(transform: (GameSettings) -> GameSettings)
}

/**
 * [SettingsRepository] backed by the `MyPrefs` SharedPreferences file, which the Java game screen
 * also reads. Disk access runs on [ioDispatcher].
 */
class SharedPreferencesSettingsRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SettingsRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Serialises read-modify-write, so two quick taps can't overwrite each other's change. */
    private val writeLock = Mutex()

    override val settings: Flow<GameSettings> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(read()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send(read())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
        .flowOn(ioDispatcher)
        .distinctUntilChanged()

    override suspend fun update(transform: (GameSettings) -> GameSettings) = withContext(ioDispatcher) {
        writeLock.withLock {
            val updated = transform(read())
            // apply(): in-memory immediately (listeners fire), written to disk in the background.
            prefs.edit {
                putInt(KEY_DIGITS, updated.digits)
                putInt(KEY_AMOUNT, updated.amount)
                putString(KEY_OPERATION, updated.operation.storedValue)
            }
        }
    }

    private fun read(): GameSettings = GameSettings.of(
        digits = prefs.getInt(KEY_DIGITS, GameSettings.DEFAULT_DIGITS),
        amount = prefs.getInt(KEY_AMOUNT, GameSettings.DEFAULT_AMOUNT),
        storedOperation = prefs.getString(KEY_OPERATION, null),
    )

    private companion object {
        const val PREFS_NAME = "MyPrefs"
        const val KEY_DIGITS = "text_digit"
        const val KEY_AMOUNT = "totalnumber"
        // The key string is what is saved on the device: renaming it would reset existing settings.
        const val KEY_OPERATION = "gamemode"
    }
}
