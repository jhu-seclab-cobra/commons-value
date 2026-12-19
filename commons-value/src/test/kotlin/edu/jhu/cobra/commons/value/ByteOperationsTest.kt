package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Tests for the byte and ASCII operations in `ByteOperations.kt`, one per distinct behavior of
 * `docs/spec-byte-operations.md`.
 *
 * - `should fold ASCII uppercase letters only` — folds `A`..`Z`, leaves non-ASCII and folded text unchanged
 * - `should map canonical text to one character per byte and return ASCII unchanged` — byte view and ASCII fast path
 * - `should invert every byte of a string value` — bitwise byte complement including bytes outside UTF-8
 * - `should combine pairwise bytes up to the shorter length` — pairwise mapping truncated to shorter operand
 * - `should combine pairwise bytes and keep the longer tail` — pairwise mapping keeping the longer operand's tail
 */
internal class ByteOperationsTest {
    @Test
    fun `should fold ASCII uppercase letters only`() {
        assertEquals("abc_123_ÅÉ\uDCC3", "AbC_123_ÅÉ\uDCC3".asciiFold())
        val alreadyFolded = "plain_Å\uDCC3"
        assertSame(alreadyFolded, alreadyFolded.asciiFold())
    }

    @Test
    fun `should map canonical text to one character per byte and return ASCII unchanged`() {
        assertEquals("Ã©_run", "é_run".byteString())
        assertEquals("Ã©_run", "\uDCC3\uDCA9_run".byteString())
        assertEquals("Ã", "\uDCC3".byteString())
        val ascii = "do_plain"
        assertSame(ascii, ascii.byteString())
    }

    @Test
    fun `should invert every byte of a string value`() {
        assertEquals("<|=V".strVal, "\u00C3\u00A9".strVal.bytewiseNot())
        assertEquals("\uDC9E".strVal, "a".strVal.bytewiseNot())
        assertEquals("\u0010@B".strVal, "\uFFFD".strVal.bytewiseNot())
    }

    @Test
    fun `should combine pairwise bytes up to the shorter length`() {
        assertEquals("ab".strVal, "abc".strVal.zipBytes("ab".strVal, shorter = true) { a, b -> a and b })
        val raw = byteArrayOf(0xC3.toByte()).strVal
        assertEquals("C".strVal, raw.zipBytes("\u007F".strVal, shorter = true) { a, b -> a and b })
        assertEquals("\uDCA2".strVal, "é".strVal.zipBytes("a".strVal, shorter = true) { a, b -> a xor b })
    }

    @Test
    fun `should combine pairwise bytes and keep the longer tail`() {
        assertEquals("abc".strVal, "abc".strVal.zipBytes("ab".strVal, shorter = false) { a, b -> a or b })
        assertEquals("abc".strVal, "ab".strVal.zipBytes("abc".strVal, shorter = false) { a, b -> a or b })
        assertEquals("\uFFFD".strVal, "a".strVal.zipBytes("\uFFFD".strVal, shorter = false) { a, b -> a or b })
    }
}
