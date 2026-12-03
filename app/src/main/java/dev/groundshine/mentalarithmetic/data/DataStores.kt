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
 * Builds the app's DataStores: one file for settings, one for best scores (different lifecycles:
 * settings are configuration, scores are progress).
 *
 * DataStore allows exactly ONE active instance per file in a process (a second one throws), so the
 * app creates each once, in [dev.groundshine.mentalarithmetic.AppContainer]. `scope` runs a store's
 * disk work and must live as long as the store; cancelling it closes the store.
 */
object DataStores {

    /** Settings file under the app's private `files/datastore/` folder (".preferences_pb" is added). */
    const val SETTINGS_FILE = "settings"

    /** Best High Score results. */
    const val SCORES_FILE = "scores"

    /** SharedPreferences file used by version 2.0.0 and earlier, migrated on first read. */
    const val LEGACY_PREFS_NAME = "MyPrefs"

    /** Settings store, plus a one-time import from [LEGACY_PREFS_NAME]. */
    fun settings(
        context: Context,
        scope: CoroutineScope,
        fileName: String = SETTINGS_FILE,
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

    /** Best-score store. */
    fun scores(context: Context, scope: CoroutineScope, fileName: String = SCORES_FILE): DataStore<Preferences> {
        val appContext = context.applicationContext
        return create(scope = scope, produceFile = { appContext.preferencesDataStoreFile(fileName) })
    }

    /** Shared configuration with any file; used directly by JVM tests. */
    internal fun create(
        scope: CoroutineScope,
        migrations: List<DataMigration<Preferences>> = emptyList(),
        produceFile: () -> File,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        // An unreadable file (e.g. cut short by a crash mid-write) is replaced by an empty one instead
        // of failing every read forever. Losing a best score is bad; a broken app is worse.
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        migrations = migrations,
        scope = scope,
        produceFile = produceFile,
    )
}
