package dev.groundshine.mentalarithmetic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GameSettingsTest {

    @Test
    fun `values in range are kept`() {
        val settings = GameSettings.of(digits = 3, amount = 7, storedMode = "Subtraction")
        assertEquals(GameSettings(3, 7, GameMode.Subtraction), settings)
    }

    @Test
    fun `out-of-range values saved by older versions are clamped`() {
        val settings = GameSettings.of(digits = 12, amount = 15, storedMode = null)
        assertEquals(GameSettings.MAX_DIGITS, settings.digits)
        assertEquals(GameSettings.MAX_AMOUNT, settings.amount)
    }

    @Test
    fun `zero and negative values are raised to the minimum`() {
        val settings = GameSettings.of(digits = 0, amount = -3, storedMode = null)
        assertEquals(1, settings.digits)
        assertEquals(1, settings.amount)
    }

    @Test
    fun `every available mode round-trips through its stored value`() {
        GameMode.entries.filter { it.isAvailable }.forEach { mode ->
            assertEquals(mode, GameMode.fromStored(mode.storedValue))
        }
    }

    @Test
    fun `coming-soon modes are not loaded even if stored`() {
        assertEquals(GameMode.AdditionOnly, GameMode.fromStored(GameMode.Multiplication.storedValue))
        assertEquals(GameMode.AdditionOnly, GameMode.fromStored(GameMode.Division.storedValue))
    }

    @Test
    fun `unknown or missing mode falls back to addition`() {
        assertEquals(GameMode.AdditionOnly, GameMode.fromStored("lol"))
        assertEquals(GameMode.AdditionOnly, GameMode.fromStored(null))
    }

    @Test
    fun `stored values never change`() {
        // The Java game screen switches on these strings, and saved settings depend on them.
        assertEquals("Addition Only", GameMode.AdditionOnly.storedValue)
        assertEquals("Subtraction", GameMode.Subtraction.storedValue)
        assertEquals("May have negative value", GameMode.MayHaveNegative.storedValue)
        assertEquals("Multiplication", GameMode.Multiplication.storedValue)
        assertEquals("Division", GameMode.Division.storedValue)
    }

    @Test
    fun `subtraction and mixed need at least two numbers`() {
        assertEquals(1, GameMode.AdditionOnly.minAmount)
        assertEquals(2, GameMode.Subtraction.minAmount)
        assertEquals(2, GameMode.MayHaveNegative.minAmount)
        // A stored "1 number + Subtraction" from an older version loads as 2 numbers.
        assertEquals(2, GameSettings.of(digits = 3, amount = 1, storedMode = "Subtraction").amount)
    }

    @Test
    fun `switching mode raises the amount when needed`() {
        val one = GameSettings(3, 1, GameMode.AdditionOnly)
        assertEquals(GameSettings(3, 2, GameMode.Subtraction), one.withMode(GameMode.Subtraction))
        assertEquals(GameSettings(3, 5, GameMode.AdditionOnly), GameSettings(3, 5, GameMode.MayHaveNegative).withMode(GameMode.AdditionOnly))
    }

    @Test
    fun `invalid settings cannot be constructed`() {
        assertThrows(IllegalArgumentException::class.java) { GameSettings(0, 4, GameMode.AdditionOnly) }
        assertThrows(IllegalArgumentException::class.java) { GameSettings(4, 11, GameMode.AdditionOnly) }
        assertThrows(IllegalArgumentException::class.java) { GameSettings(4, 4, GameMode.Division) }
        assertThrows(IllegalArgumentException::class.java) { GameSettings(4, 1, GameMode.Subtraction) }
    }
}
