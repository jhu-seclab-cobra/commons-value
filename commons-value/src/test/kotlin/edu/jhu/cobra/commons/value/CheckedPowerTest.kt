package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests for [checkedPower], one per distinct behavior of the spec in `docs/spec-checked-power.md`.
 *
 * - `should give the exact power when no product overflows` — exact completion, including exponent 0
 * - `should accept a product that lands on Long MIN_VALUE` — overflow test at the negative bound
 * - `should continue with the pending product when a multiplication overflows` — overflow of a multiplication
 * - `should continue with the pending product when a square overflows` — overflow of a square
 */
internal class CheckedPowerTest {
    private fun exactOrNull(
        base: Long,
        exponent: Long,
    ): Long? = checkedPower(base, exponent, finishExact = { it }, finishOverflow = { _, _, _ -> null })

    private fun overflowOrNull(
        base: Long,
        exponent: Long,
    ): Triple<Double, Double, Long>? =
        checkedPower(
            base,
            exponent,
            finishExact = { null },
            finishOverflow = { scale, factor, remaining -> Triple(scale, factor, remaining) },
        )

    @Test
    fun `should give the exact power when no product overflows`() {
        assertEquals(81L, exactOrNull(3, 4))
        assertEquals(-27L, exactOrNull(-3, 3))
        assertEquals(1L, exactOrNull(7, 0))
    }

    @Test
    fun `should accept a product that lands on Long MIN_VALUE`() {
        assertEquals(Long.MIN_VALUE, exactOrNull(-2, 63))
    }

    @Test
    fun `should continue with the pending product when a multiplication overflows`() {
        // 2^63: the last multiplication of 2^31 by 2^32 overflows with nothing left to raise.
        assertEquals(Triple(9.223372036854775807E18, 4294967296.0, 0L), overflowOrNull(2, 63))
    }

    @Test
    fun `should continue with the pending product when a square overflows`() {
        // (2^32)^3: after the first multiplication the square of 2^32 overflows with one power left.
        assertEquals(Triple(4294967296.0, 1.8446744073709552E19, 1L), overflowOrNull(1L shl 32, 3))
    }
}
