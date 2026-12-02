package dev.groundshine.mentalarithmetic.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import java.io.File

/**
 * Builds the DataStore that holds the player's settings.
 *
 * DataStore allows exactly ONE active instance per file in a process (a second one throws), so the
 * app creates it once, in [dev.groundshine.mentalarithmetic.AppContainer]. [scope] runs its disk
 * work and must live as long as the store; cancelling it closes the store.
 */
object SettingsDataStore {

    /** File name under the app's private `files/datastore/` folder (".preferences_pb" is added). */
    const val FILE_NAME = "settings"

    /** SharedPreferences file used by version 2.0.0 and earlier, migrated on first read. */
    const val LEGACY_PREFS_NAME = "MyPrefs"

    /** The production store: app-private file, plus a one-time import from [LEGACY_PREFS_NAME]. */
    fun create(
        context: Context,
        scope: CoroutineScope,
        fileName: String = FILE_NAME,
        legacyPrefsName: String = LEGACY_PREFS_NAME,
    ): DataStore<Preferences> {
        val appContext = context.applicationContext
        return create(
            scope = scope,
            // Copies every key with its type, then deletes the old file. Runs before the first read
            // and never again once it succeeded.
            migrations = listOf(SharedPreferencesMigration(appContext, legacyPrefsName)),
            produceFile = { appContext.preferencesDataStoreFile(fileName) },
        )
    }

    /** Same configuration with any file; used directly by JVM tests. */
    internal fun create(
        scope: CoroutineScope,
        migrations: List<DataMigration<Preferences>> = emptyList(),
        produceFile: () -> File,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        // An unreadable file (e.g. cut short by a crash mid-write) is replaced by defaults instead of
        // failing every read forever. Settings are cheap to lose; a broken app is not.
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = migrations,
        scope = scope,
        produceFile = produceFile,
    )
}
