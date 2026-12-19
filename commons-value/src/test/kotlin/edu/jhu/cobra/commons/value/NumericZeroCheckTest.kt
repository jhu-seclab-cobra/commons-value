package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests for [isZero], one per distinct behavior.
 *
 * - `should return true for integer and floating zero` — zero of each numeric kind
 * - `should return true for negative floating zero` — signed floating zero
 * - `should return false for NaN and nonzero numbers` — non-zero numeric values and NaN
 * - `should return false for non-numeric primitives` — string, boolean, null and Unsure
 */
internal class NumericZeroCheckTest {
    @Test
    fun `should return true for integer and floating zero`() {
        assertTrue(0L.intVal.isZero())
        assertTrue(0.0.floatVal.isZero())
    }

    @Test
    fun `should return true for negative floating zero`() {
        assertTrue((-0.0).floatVal.isZero())
    }

    @Test
    fun `should return false for NaN and nonzero numbers`() {
        assertFalse(Double.NaN.floatVal.isZero())
        assertFalse(1L.intVal.isZero())
        assertFalse(1.5.floatVal.isZero())
    }

    @Test
    fun `should return false for non-numeric primitives`() {
        assertFalse("0".strVal.isZero())
        assertFalse(BoolVal.F.isZero())
        assertFalse(NullVal.isZero())
        assertFalse(Unsure.NUM.isZero())
    }
}
