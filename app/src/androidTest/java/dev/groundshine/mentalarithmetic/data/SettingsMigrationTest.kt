package dev.groundshine.mentalarithmetic.data

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Upgrading from 2.0.0 (SharedPreferences) must keep the player's settings. Runs on a device because
 * the migration needs a real Context. Uses its own file names, so the app's real settings are untouched.
 */
@RunWith(AndroidJUnit4::class)
class SettingsMigrationTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    @After
    fun tearDown() {
        scope.cancel()
        context.preferencesDataStoreFile(STORE_FILE).delete()
        context.deleteSharedPreferences(LEGACY_PREFS)
    }

    @Test
    fun settingsSavedBy200AreCarriedOverAndOldFileRemoved() = runBlocking {
        // Exactly what 2.0.0 wrote (same keys and types).
        val legacy = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
        legacy.edit(commit = true) {
            putInt("text_digit", 6)
            putInt("totalnumber", 3)
            putString("gamemode", "May have negative value")
        }

        val store = SettingsDataStore.create(context, scope, STORE_FILE, LEGACY_PREFS)
        val settings = DataStoreSettingsRepository(store).settings.first()

        assertEquals(GameSettings(digits = 6, amount = 3, operation = Operation.Mixed), settings)
        assertTrue("old SharedPreferences should be emptied", legacy.all.isEmpty())
    }

    private companion object {
        const val STORE_FILE = "settings_migration_test"
        const val LEGACY_PREFS = "MyPrefs_migration_test"
    }
}
