package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Tests for [decimalPrefix], one per distinct behavior of the spec in `docs/spec-decimal-prefix.md`.
 *
 * - `should keep the sign and stop at the first non-numeric character` — sign and digits
 * - `should accept a fraction without integer digits` — fraction only
 * - `should keep an exponent that has digits` — exponent with digits
 * - `should drop an exponent that has no digits` — exponent without digits
 * - `should return null when no digit precedes or follows the decimal point` — no prefix
 */
internal class DecimalPrefixTest {
    @Test
    fun `should keep the sign and stop at the first non-numeric character`() {
        assertEquals("5", "5abc".decimalPrefix())
        assertEquals("-12.", "-12.x".decimalPrefix())
        assertEquals("+7", "+7 ".decimalPrefix())
    }

    @Test
    fun `should accept a fraction without integer digits`() {
        assertEquals(".5", ".5".decimalPrefix())
        assertEquals("-.5", "-.5z".decimalPrefix())
    }

    @Test
    fun `should keep an exponent that has digits`() {
        assertEquals("1e+5", "1e+5".decimalPrefix())
        assertEquals("2.5E-3", "2.5E-3x".decimalPrefix())
    }

    @Test
    fun `should drop an exponent that has no digits`() {
        assertEquals("1", "1e".decimalPrefix())
        assertEquals("1", "1e+".decimalPrefix())
        assertEquals("1.5", "1.5ex".decimalPrefix())
    }

    @Test
    fun `should return null when no digit precedes or follows the decimal point`() {
        assertNull("abc".decimalPrefix())
        assertNull(".".decimalPrefix())
        assertNull("".decimalPrefix())
        assertNull("-e5".decimalPrefix())
    }
}
