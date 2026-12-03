package dev.groundshine.mentalarithmetic.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Runs the real DataStore against a temporary file: no Android device needed. */
class DataStoreBestScoreRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val easy = GameSettings(1, 2, Operation.Addition)
    private val hard = GameSettings(6, 8, Operation.Mixed)

    private fun TestScope.repository() =
        DataStoreBestScoreRepository(DataStores.create(backgroundScope) { File(tmp.root, "scores.preferences_pb") })

    @Test
    fun `no best score yet is 0`() = runTest {
        assertEquals(0, repository().bestScores.first().of(easy))
    }

    @Test
    fun `a higher score becomes the best, a lower one doesn't`() = runTest {
        val repository = repository()
        assertTrue(repository.submit(easy, 7))
        assertFalse(repository.submit(easy, 5))
        assertFalse("equal is not a new best", repository.submit(easy, 7))
        assertTrue(repository.submit(easy, 9))
        assertEquals(9, repository.bestScores.first().of(easy))
    }

    @Test
    fun `each settings combination has its own best`() = runTest {
        val repository = repository()
        repository.submit(easy, 20)
        repository.submit(hard, 3)
        val best = repository.bestScores.first()
        assertEquals(20, best.of(easy))
        assertEquals(3, best.of(hard))
        assertEquals(0, best.of(easy.copy(digits = 2)))
    }

    @Test
    fun `zero is never saved`() = runTest {
        val repository = repository()
        assertFalse(repository.submit(easy, 0))
        assertEquals(BestScores.None, repository.bestScores.first())
    }

    @Test
    fun `runs finishing together keep the highest score`() = runTest {
        val repository = repository()
        val results = mutableListOf<Boolean>()
        listOf(4, 9, 6).map { score -> launch { results += repository.submit(easy, score) } }.forEach { it.join() }
        assertEquals(9, repository.bestScores.first().of(easy))
        assertTrue(results.contains(true))
    }

    @Test
    fun `saved keys don't depend on enum names`() {
        // Renaming Operation.Addition must not orphan saved scores: the key uses the stored value.
        assertEquals("best.Addition Only.1.2", BestScores.keyOf(easy))
    }
}
