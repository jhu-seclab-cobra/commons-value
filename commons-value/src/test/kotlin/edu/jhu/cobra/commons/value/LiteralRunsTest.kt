package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests for literal-run merging and anchored byte matching in `LiteralRuns.kt`, one per distinct behavior of
 * `docs/spec-literal-runs.md`.
 *
 * - `should merge adjacent literals into canonical text of their joined bytes` — adjacent run merging
 * - `should drop empty literal runs beside other parts and keep one empty literal when empty` — empty runs
 * - `should match sole parts and anchored leading and trailing literals by bytes` — anchored endpoints
 * - `should match interior literals at their earliest non-overlapping byte position` — interior matching
 * - `should reject adjacent literal parts without an intervening gap` — non-canonical input rejection
 */
internal class LiteralRunsTest {
    @Test
    fun `should merge adjacent literals into canonical text of their joined bytes`() {
        val c3 = byteArrayOf(0xC3.toByte()).strVal.core
        val a9 = byteArrayOf(0xA9.toByte()).strVal.core
        val parts = listOf("a$c3", a9, null, "b", "c")
        assertEquals(listOf("aé", null, "bc"), mergeLiteralRuns(parts, { it }, { it }))
    }

    @Test
    fun `should drop empty literal runs beside other parts and keep one empty literal when empty`() {
        assertEquals(listOf(null), mergeLiteralRuns(listOf("", null, ""), { it }, { it }))
        assertEquals(listOf(""), mergeLiteralRuns(emptyList<String?>(), { it }, { it }))
        assertEquals(listOf(""), mergeLiteralRuns(listOf("", ""), { it }, { it }))
    }

    @Test
    fun `should match sole parts and anchored leading and trailing literals by bytes`() {
        assertTrue("é".matchesLiteralParts(listOf("\uDCC3\uDCA9")) { it })
        assertFalse("é_x".matchesLiteralParts(listOf("é")) { it })
        assertTrue("anything".matchesLiteralParts(listOf<String?>(null)) { it })
        assertTrue("é_run".matchesLiteralParts(listOf("\uDCC3", null, "run")) { it })
        assertTrue("ab".matchesLiteralParts(listOf("a", null, "b")) { it })
        assertFalse("a".matchesLiteralParts(listOf("a", null, "b")) { it })
        assertFalse("xab".matchesLiteralParts(listOf("a", null, "b")) { it })
    }

    @Test
    fun `should match interior literals at their earliest non-overlapping byte position`() {
        val pattern = listOf("a", null, "ab", null, "bc", null, "z")
        assertTrue("a_ab_bc_z".matchesLiteralParts(pattern) { it })
        assertTrue("a_abxabbc_z".matchesLiteralParts(pattern) { it })
        assertFalse("a_abc_z".matchesLiteralParts(pattern) { it })
        assertFalse("a_bc_ab_z".matchesLiteralParts(pattern) { it })
    }

    @Test
    fun `should reject adjacent literal parts without an intervening gap`() {
        assertFailsWith<IllegalArgumentException> {
            "axb".matchesLiteralParts(listOf("a", "b")) { it }
        }
    }
}
