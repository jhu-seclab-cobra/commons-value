package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Tests for [truncatedIntVal], one per distinct behavior of `docs/design-float-truncation.md`.
 *
 * - `should truncate a fractional value toward zero` — both signs
 * - `should include the lowest long` — lower bound inclusive
 * - `should include the largest double below 2^63` — upper edge inside
 * - `should exclude 2^63` — upper bound exclusive
 * - `should give null for NaN and the infinities` — non-finite values
 */
internal class FloatTruncationTest {
    @Test
    fun `should truncate a fractional value toward zero`() {
        assertEquals(2L.intVal, 2.9.truncatedIntVal())
        assertEquals((-2L).intVal, (-2.9).truncatedIntVal())
    }

    @Test
    fun `should include the lowest long`() {
        assertEquals(Long.MIN_VALUE.intVal, Long.MIN_VALUE.toDouble().truncatedIntVal())
    }

    @Test
    fun `should include the largest double below 2^63`() {
        val largest = Math.nextDown(Long.MAX_VALUE.toDouble())
        assertEquals(largest.toLong().intVal, largest.truncatedIntVal())
    }

    @Test
    fun `should exclude 2^63`() {
        assertNull(Long.MAX_VALUE.toDouble().truncatedIntVal())
    }

    @Test
    fun `should give null for NaN and the infinities`() {
        assertNull(Double.NaN.truncatedIntVal())
        assertNull(Double.POSITIVE_INFINITY.truncatedIntVal())
        assertNull(Double.NEGATIVE_INFINITY.truncatedIntVal())
    }
}
