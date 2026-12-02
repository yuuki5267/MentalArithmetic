package dev.groundshine.mentalarithmetic.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Runs the real DataStore against a temporary file: no Android device needed. */
class DataStoreSettingsRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val file: File get() = File(tmp.root, "settings.preferences_pb")

    /** A store whose scope ends with the test, so the "one instance per file" rule is respected. */
    private fun TestScope.newStore(scope: CoroutineScope = backgroundScope): DataStore<Preferences> =
        SettingsDataStore.create(scope) { file }

    @Test
    fun `empty store gives the defaults`() = runTest {
        val repository = DataStoreSettingsRepository(newStore())
        assertEquals(GameSettings.Default, repository.settings.first())
    }

    @Test
    fun `update is saved and read back`() = runTest {
        val repository = DataStoreSettingsRepository(newStore())
        repository.update { GameSettings(digits = 6, amount = 3, operation = Operation.Mixed) }
        assertEquals(GameSettings(6, 3, Operation.Mixed), repository.settings.first())
    }

    @Test
    fun `settings survive closing and reopening the store`() = runTest {
        val firstScope = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
        DataStoreSettingsRepository(newStore(firstScope))
            .update { GameSettings(digits = 2, amount = 7, operation = Operation.Subtraction) }
        firstScope.coroutineContext[Job]!!.cancelAndJoin() // like the process ending

        val reopened = DataStoreSettingsRepository(newStore())
        assertEquals(GameSettings(2, 7, Operation.Subtraction), reopened.settings.first())
    }

    @Test
    fun `concurrent updates are not lost`() = runTest {
        val repository = DataStoreSettingsRepository(newStore())
        val start = repository.settings.first().digits
        // Each update reads the current value and adds one; without a transaction one would be lost.
        List(3) { launch { repository.update { it.copy(digits = it.digits + 1) } } }.forEach { it.join() }
        assertEquals(start + 3, repository.settings.first().digits)
    }

    @Test
    fun `out-of-range and unknown stored values are clamped`() = runTest {
        val store = newStore()
        store.edit {
            it[DataStoreSettingsRepository.Keys.DIGITS] = 99
            it[DataStoreSettingsRepository.Keys.AMOUNT] = -5
            it[DataStoreSettingsRepository.Keys.OPERATION] = "Juggling"
        }
        val settings = DataStoreSettingsRepository(store).settings.first()
        assertEquals(GameSettings(GameSettings.MAX_DIGITS, 1, Operation.Addition), settings)
    }

    @Test
    fun `corrupted file falls back to the defaults`() = runTest {
        file.writeBytes(ByteArray(16) { 0xFF.toByte() }) // not a valid preferences file
        val repository = DataStoreSettingsRepository(newStore())
        assertEquals(GameSettings.Default, repository.settings.first())
    }
}
