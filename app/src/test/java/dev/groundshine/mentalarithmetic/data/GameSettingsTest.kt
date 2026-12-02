package dev.groundshine.mentalarithmetic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GameSettingsTest {

    @Test
    fun `values in range are kept`() {
        val settings = GameSettings.of(digits = 3, amount = 7, storedOperation = "Subtraction")
        assertEquals(GameSettings(3, 7, Operation.Subtraction), settings)
    }

    @Test
    fun `out-of-range values saved by older versions are clamped`() {
        val settings = GameSettings.of(digits = 12, amount = 15, storedOperation = null)
        assertEquals(GameSettings.MAX_DIGITS, settings.digits)
        assertEquals(GameSettings.MAX_AMOUNT, settings.amount)
    }

    @Test
    fun `zero and negative values are raised to the minimum`() {
        val settings = GameSettings.of(digits = 0, amount = -3, storedOperation = null)
        assertEquals(1, settings.digits)
        assertEquals(1, settings.amount)
    }

    @Test
    fun `every available operation round-trips through its stored value`() {
        Operation.entries.filter { it.isAvailable }.forEach { operation ->
            assertEquals(operation, Operation.fromStored(operation.storedValue))
        }
    }

    @Test
    fun `coming-soon operations are not loaded even if stored`() {
        assertEquals(Operation.Addition, Operation.fromStored(Operation.Multiplication.storedValue))
        assertEquals(Operation.Addition, Operation.fromStored(Operation.Division.storedValue))
    }

    @Test
    fun `unknown or missing operation falls back to addition`() {
        assertEquals(Operation.Addition, Operation.fromStored("lol"))
        assertEquals(Operation.Addition, Operation.fromStored(null))
    }

    @Test
    fun `stored values never change`() {
        // The Java game screen switches on these strings, and saved settings depend on them.
        assertEquals("Addition Only", Operation.Addition.storedValue)
        assertEquals("Subtraction", Operation.Subtraction.storedValue)
        assertEquals("May have negative value", Operation.Mixed.storedValue)
        assertEquals("Multiplication", Operation.Multiplication.storedValue)
        assertEquals("Division", Operation.Division.storedValue)
    }

    @Test
    fun `subtraction and mixed need at least two numbers`() {
        assertEquals(1, Operation.Addition.minAmount)
        assertEquals(2, Operation.Subtraction.minAmount)
        assertEquals(2, Operation.Mixed.minAmount)
        // A stored "1 number + Subtraction" from an older version loads as 2 numbers.
        assertEquals(2, GameSettings.of(digits = 3, amount = 1, storedOperation = "Subtraction").amount)
    }

    @Test
    fun `switching operation raises the amount when needed`() {
        val one = GameSettings(3, 1, Operation.Addition)
        assertEquals(GameSettings(3, 2, Operation.Subtraction), one.withOperation(Operation.Subtraction))
        assertEquals(GameSettings(3, 5, Operation.Addition), GameSettings(3, 5, Operation.Mixed).withOperation(Operation.Addition))
    }

    @Test
    fun `invalid settings cannot be constructed`() {
        assertThrows(IllegalArgumentException::class.java) { GameSettings(0, 4, Operation.Addition) }
        assertThrows(IllegalArgumentException::class.java) { GameSettings(4, 11, Operation.Addition) }
        assertThrows(IllegalArgumentException::class.java) { GameSettings(4, 4, Operation.Division) }
        assertThrows(IllegalArgumentException::class.java) { GameSettings(4, 1, Operation.Subtraction) }
    }
}
