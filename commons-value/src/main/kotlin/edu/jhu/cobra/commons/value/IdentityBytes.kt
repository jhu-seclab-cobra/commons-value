package edu.jhu.cobra.commons.value

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest

// Design: docs/design-byte-operations.md#identity-bytes

// The byte encoding of text and values that a digest of identities reads; the page is docs/spec-identity-bytes.md.

private const val SURROGATE_FORM_BYTES = 3
private const val LEAD_THREE_BYTES = 0xE0
private const val LEAD_SHIFT = 12
private const val CONTINUATION = 0x80
private const val CONTINUATION_SHIFT = 6
private const val CONTINUATION_BITS = 0x3F

// The private-use character that opens the escape of a kept surrogate; a literal one is doubled.
private const val ESCAPE_OPEN = ''
private const val UNIT_DIGITS = 4
private const val HEX_RADIX = 16

private val STR_BYTES_OPEN = "StrVal{".toByteArray(Charsets.UTF_8)
private val STR_BYTES_CLOSE = "}".toByteArray(Charsets.UTF_8)
private val STR_TEXT_OPEN = "StrVal(".toByteArray(Charsets.UTF_8)
private val STR_TEXT_CLOSE = ")".toByteArray(Charsets.UTF_8)

/**
 * Encodes the text as the UTF-8 of each character and the three-byte generalized UTF-8 form of each unpaired
 * surrogate (`ED B3 BF` for U+DCFF), the units U+DC80..U+DCFF included. The encoding is injective on strings, and
 * a text without an unpaired surrogate gives its UTF-8. The work is linear in the length of the text.
 */
public fun String.encodeGeneralizedUtf8(): ByteArray {
    if (none { it.isSurrogate() }) return toByteArray(Charsets.UTF_8)
    val bytes = ByteArrayOutputStream(length * SURROGATE_FORM_BYTES)
    var runStart = 0
    forEachUnpairedSurrogate { index, unit ->
        bytes.write(substring(runStart, index).toByteArray(Charsets.UTF_8))
        bytes.write(LEAD_THREE_BYTES or (unit.code shr LEAD_SHIFT))
        bytes.write(CONTINUATION or ((unit.code shr CONTINUATION_SHIFT) and CONTINUATION_BITS))
        bytes.write(CONTINUATION or (unit.code and CONTINUATION_BITS))
        runStart = index + 1
    }
    bytes.write(substring(runStart).toByteArray(Charsets.UTF_8))
    return bytes.toByteArray()
}

/**
 * The bytes that stand for this value in a digest of identities.
 *
 * A [StrVal] without a kept surrogate gives [StrVal.toByteArray] between `StrVal{` and `}`. A [StrVal] with a kept
 * surrogate shares its bytes with the value of those bytes, so it gives the [encodeGeneralizedUtf8] of its core
 * between `StrVal(` and `)`, a frame no other value starts with. Any other value gives the
 * [encodeGeneralizedUtf8] of its `toString()` text. Two different values of the string form never give the same bytes.
 */
public fun IPrimitiveVal.identityBytes(): ByteArray =
    when {
        this !is StrVal -> toString().encodeGeneralizedUtf8()
        core.hasKeptSurrogate() -> STR_TEXT_OPEN + core.encodeGeneralizedUtf8() + STR_TEXT_CLOSE
        else -> STR_BYTES_OPEN + toByteArray() + STR_BYTES_CLOSE
    }

/**
 * Feeds [part] to this digest after its length as 4 bytes, big endian, so that two different lists of parts never
 * share the bytes the digest reads.
 */
public fun MessageDigest.updateFramed(part: ByteArray) {
    update(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(part.size).array())
    update(part)
}

/** Whether the unit at [index] is a high surrogate and the unit after it is a low surrogate. */
public fun String.hasSurrogatePairAt(index: Int): Boolean =
    this[index].isHighSurrogate() && index + 1 < length && this[index + 1].isLowSurrogate()

/**
 * Whether the text holds a kept surrogate, an unpaired surrogate outside U+DC80..U+DCFF. The walk reads each unit
 * once.
 */
internal fun String.hasKeptSurrogate(): Boolean {
    forEachUnpairedSurrogate { _, unit -> if (!unit.isByteOutsideUtf8()) return true }
    return false
}

/**
 * Whether a [StrVal] in this value holds a kept surrogate. The walk covers lists, sets, and maps by their keys and
 * their values, and reads each element once.
 */
public fun IValue.holdsKeptSurrogate(): Boolean =
    when (this) {
        is StrVal -> core.hasKeptSurrogate()
        is ListVal -> any { it.holdsKeptSurrogate() }
        is SetVal -> any { it.holdsKeptSurrogate() }
        is MapVal -> any { (key, value) -> key.hasKeptSurrogate() || value.holdsKeptSurrogate() }
        else -> false
    }

/**
 * A copy of this value whose every string, and every map key, is [String.escapeKeptSurrogates] of the original.
 * Lists, sets and maps are copied; any other value is returned as it is.
 */
public fun IValue.escapeKeptSurrogates(): IValue =
    when (this) {
        is StrVal -> StrVal(core.escapeKeptSurrogates())
        is ListVal -> ListVal(map { it.escapeKeptSurrogates() })
        is SetVal -> SetVal(map { it.escapeKeptSurrogates() })
        is MapVal -> MapVal(entries.associate { (k, v) -> k.escapeKeptSurrogates() to v.escapeKeptSurrogates() })
        else -> this
    }

/**
 * The text with each kept surrogate written as U+E000 and its four lowercase hexadecimal digits, and each literal
 * U+E000 written twice. The rewrite is injective: after U+E000 comes either U+E000 or four digits, so the surrogate
 * or the literal character is read back. A surrogate pair and the units U+DC80..U+DCFF stay as they are, so the
 * result holds no kept surrogate. The work is linear in the length of the text.
 */
public fun String.escapeKeptSurrogates(): String {
    val escaped = StringBuilder(length)
    var index = 0
    while (index < length) {
        val unit = this[index]
        val paired = hasSurrogatePairAt(index)
        when {
            paired -> escaped.append(unit).append(this[index + 1])
            unit == ESCAPE_OPEN -> escaped.append(ESCAPE_OPEN).append(ESCAPE_OPEN)
            unit.isSurrogate() && !unit.isByteOutsideUtf8() -> escaped.append(ESCAPE_OPEN).append(hexDigits(unit))
            else -> escaped.append(unit)
        }
        index += if (paired) 2 else 1
    }
    return escaped.toString()
}

private fun hexDigits(unit: Char): String = unit.code.toString(HEX_RADIX).padStart(UNIT_DIGITS, '0')

// Calls [visit] with the index and the unit of each unpaired surrogate; a surrogate pair is skipped as one character.
private inline fun String.forEachUnpairedSurrogate(visit: (Int, Char) -> Unit) {
    var index = 0
    while (index < length) {
        val unit = this[index]
        val paired = hasSurrogatePairAt(index)
        if (!paired && unit.isSurrogate()) visit(index, unit)
        index += if (paired) 2 else 1
    }
}
