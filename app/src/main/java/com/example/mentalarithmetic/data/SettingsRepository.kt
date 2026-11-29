package com.example.mentalarithmetic.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

/**
 * Reads the player's [GameSettings] from the `MyPrefs` SharedPreferences file that the Settings and
 * game screens use.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Emits the current settings on collection, then again whenever they change.
     *
     * The first read touches disk, so it runs on [Dispatchers.IO]. Collectors stop the
     * listener automatically when they are cancelled (e.g. when the screen leaves the foreground).
     */
    val settings: Flow<GameSettings> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(read()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send(read())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
        .flowOn(Dispatchers.IO)
        .distinctUntilChanged()

    private fun read(): GameSettings = GameSettings.of(
        digits = prefs.getInt(KEY_DIGITS, GameSettings.DEFAULT_DIGITS),
        amount = prefs.getInt(KEY_AMOUNT, GameSettings.DEFAULT_AMOUNT),
        storedMode = prefs.getString(KEY_MODE, null),
    )

    private companion object {
        const val PREFS_NAME = "MyPrefs"
        const val KEY_DIGITS = "text_digit"
        const val KEY_AMOUNT = "totalnumber"
        const val KEY_MODE = "gamemode"
    }
}
