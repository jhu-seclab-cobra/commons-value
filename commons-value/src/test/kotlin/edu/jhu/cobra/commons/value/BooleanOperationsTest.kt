package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertSame

/**
 * Tests for [not], [and], [or], and [xor] on [BoolVal], one per operator across all truth-table inputs.
 *
 * - `should negate boolean value` — logical NOT on T and F
 * - `should compute logical and across all pairs` — truth table of AND
 * - `should compute logical or across all pairs` — truth table of OR
 * - `should compute logical xor across all pairs` — truth table of XOR
 */
internal class BooleanOperationsTest {
    @Test
    fun `should negate boolean value`() {
        assertSame(BoolVal.F, !BoolVal.T)
        assertSame(BoolVal.T, !BoolVal.F)
    }

    @Test
    fun `should compute logical and across all pairs`() {
        assertSame(BoolVal.T, BoolVal.T and BoolVal.T)
        assertSame(BoolVal.F, BoolVal.T and BoolVal.F)
        assertSame(BoolVal.F, BoolVal.F and BoolVal.T)
        assertSame(BoolVal.F, BoolVal.F and BoolVal.F)
    }

    @Test
    fun `should compute logical or across all pairs`() {
        assertSame(BoolVal.T, BoolVal.T or BoolVal.T)
        assertSame(BoolVal.T, BoolVal.T or BoolVal.F)
        assertSame(BoolVal.T, BoolVal.F or BoolVal.T)
        assertSame(BoolVal.F, BoolVal.F or BoolVal.F)
    }

    @Test
    fun `should compute logical xor across all pairs`() {
        assertSame(BoolVal.F, BoolVal.T xor BoolVal.T)
        assertSame(BoolVal.T, BoolVal.T xor BoolVal.F)
        assertSame(BoolVal.T, BoolVal.F xor BoolVal.T)
        assertSame(BoolVal.F, BoolVal.F xor BoolVal.F)
    }
}
