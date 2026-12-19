package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * Tests for [computeConverted], one per distinct behavior.
 *
 * - `should return null when left conversion fails` — left conversion returns null
 * - `should return null when right conversion fails` — right conversion returns null
 * - `should apply operation when both conversions succeed` — returns operation result preserving operand order
 * - `should not invoke operation after a failed conversion` — operation is skipped when either side fails
 */
internal class BinaryConversionTest {
    @Test
    fun `should return null when left conversion fails`() {
        val result =
            computeConverted(
                left = "bad".strVal,
                right = 2.intVal,
                convert = { it as? IntVal },
                op = { a, b -> (a.core + b.core).intVal },
            )
        assertNull(result)
    }

    @Test
    fun `should return null when right conversion fails`() {
        val result =
            computeConverted(
                left = 1.intVal,
                right = "bad".strVal,
                convert = { it as? IntVal },
                op = { a, b -> (a.core + b.core).intVal },
            )
        assertNull(result)
    }

    @Test
    fun `should apply operation when both conversions succeed`() {
        val result =
            computeConverted(
                left = 10.intVal,
                right = 3.intVal,
                convert = { it as? IntVal },
                op = { a, b -> (a.core - b.core).intVal },
            )
        assertEquals(7.intVal, result)
    }

    @Test
    fun `should not invoke operation after a failed conversion`() {
        var invoked = false
        computeConverted(
            left = 1.intVal,
            right = "bad".strVal,
            convert = { it as? IntVal },
            op = { a, b ->
                invoked = true
                (a.core + b.core).intVal
            },
        )
        assertFalse(invoked)
    }
}
