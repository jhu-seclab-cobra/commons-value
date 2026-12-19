package edu.jhu.cobra.commons.value

import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests for the identity bytes of `docs/spec-identity-bytes.md`, one per distinct behavior.
 *
 * - `should encode text without an unpaired surrogate as its UTF-8` — plain text and a surrogate pair
 * - `should encode a lone surrogate as its three-byte form` — a kept surrogate between characters
 * - `should encode a byte unit as its three-byte form` — U+DCFF, the unit [Char.isByteOutsideUtf8] accepts
 * - `should read a surrogate pair as one character` — the low unit of a pair is no lone surrogate
 * - `should frame a part by its length` — 4 bytes big endian before the part
 * - `should frame a string value by the bytes it stands for` — `StrVal{` and `}`
 * - `should frame a string value with a kept surrogate by its text` — `StrVal(` and `)`
 * - `should give another value the bytes of its text` — a non-string primitive
 * - `should escape a kept surrogate and a literal U+E000` — four digits and a doubled character
 * - `should keep a pair and a byte unit when escaping` — no kept surrogate in the result
 * - `should find a kept surrogate in a list, a set and a map` — containers, map keys and values
 * - `should escape the strings of a container` — list, set and map copy
 */
internal class IdentityBytesTest {
    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }

    @Test
    fun `should encode text without an unpaired surrogate as its UTF-8`() {
        val text = "aé💀"
        assertContentEquals(text.toByteArray(Charsets.UTF_8), text.encodeGeneralizedUtf8())
        assertEquals("", "".encodeGeneralizedUtf8().hex())
    }

    @Test
    fun `should encode a lone surrogate as its three-byte form`() {
        assertEquals("61eda0bd62", "a\uD83Db".encodeGeneralizedUtf8().hex())
        assertEquals("edb080", "\uDC00".encodeGeneralizedUtf8().hex())
    }

    @Test
    fun `should encode a byte unit as its three-byte form`() {
        assertTrue('\uDCFF'.isByteOutsideUtf8())
        assertEquals("edb3bf", "\uDCFF".encodeGeneralizedUtf8().hex())
        assertEquals("ff", "\uDCFF".strVal.toByteArray().hex())
    }

    @Test
    fun `should read a surrogate pair as one character`() {
        val text = "💀\uDC80\uD83D"
        assertTrue(text.hasSurrogatePairAt(0))
        assertFalse(text.hasSurrogatePairAt(1))
        assertFalse(text.hasSurrogatePairAt(3))
        assertEquals("f09f9280edb280eda0bd", text.encodeGeneralizedUtf8().hex())
    }

    @Test
    fun `should frame a part by its length`() {
        val framed = MessageDigest.getInstance("SHA-256").apply { updateFramed("ab".toByteArray()) }.digest()
        val expected = MessageDigest.getInstance("SHA-256").digest(byteArrayOf(0, 0, 0, 2, 0x61, 0x62))
        assertContentEquals(expected, framed)
    }

    @Test
    fun `should frame a string value by the bytes it stands for`() {
        assertEquals("StrVal{ab}", String(StrVal("ab").identityBytes(), Charsets.UTF_8))
        assertEquals("53747256616c7bff7d", StrVal("\uDCFF").identityBytes().hex())
    }

    @Test
    fun `should frame a string value with a kept surrogate by its text`() {
        // U+D83D and the three units DCED DCA0 DCBD share the bytes ED A0 BD; the frames tell them apart.
        assertEquals("53747256616c28eda0bd29", StrVal("\uD83D").identityBytes().hex())
        assertEquals("53747256616c7beda0bd7d", StrVal("\uDCED\uDCA0\uDCBD").identityBytes().hex())
    }

    @Test
    fun `should give another value the bytes of its text`() {
        assertContentEquals(IntVal(7).toString().toByteArray(Charsets.UTF_8), IntVal(7).identityBytes())
        assertContentEquals("NullVal".toByteArray(Charsets.UTF_8), NullVal.identityBytes())
    }

    @Test
    fun `should escape a kept surrogate and a literal U+E000`() {
        assertEquals("d83d", "\uD83D".escapeKeptSurrogates())
        assertEquals("d83d", "d83d".escapeKeptSurrogates())
        assertEquals("adc00", "a\uDC00".escapeKeptSurrogates())
    }

    @Test
    fun `should keep a pair and a byte unit when escaping`() {
        val text = "💀\uDCFF"
        assertEquals(text, text.escapeKeptSurrogates())
        assertFalse(text.escapeKeptSurrogates().hasKeptSurrogate())
    }

    @Test
    fun `should find a kept surrogate in a list, a set and a map`() {
        assertTrue(ListVal(listOf(StrVal("x\uD83D"))).holdsKeptSurrogate())
        assertTrue(SetVal(listOf(StrVal("\uDC00"))).holdsKeptSurrogate())
        assertTrue(MapVal(mapOf("k\uD83D" to IntVal(1))).holdsKeptSurrogate())
        assertTrue(MapVal(mapOf("k" to ListVal(listOf(StrVal("\uD800"))))).holdsKeptSurrogate())
        assertFalse(ListVal(listOf(StrVal("\uDCFF"), IntVal(1), StrVal("💀"))).holdsKeptSurrogate())
    }

    @Test
    fun `should escape the strings of a container`() {
        val list = ListVal(listOf(StrVal("\uD83D"), IntVal(1)))
        assertEquals(ListVal(listOf(StrVal("d83d"), IntVal(1))), list.escapeKeptSurrogates())
        assertEquals(SetVal(listOf(StrVal(""))), SetVal(listOf(StrVal(""))).escapeKeptSurrogates())
        val map = MapVal(mapOf("k\uD83D" to StrVal("v\uDC00")))
        assertEquals(MapVal(mapOf("kd83d" to StrVal("vdc00"))), map.escapeKeptSurrogates())
    }
}
