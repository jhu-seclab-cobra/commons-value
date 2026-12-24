package edu.jhu.cobra.commons.value

// Design: docs/design-byte-operations.md#byte-and-ascii-operations

/**
 * Folds ASCII uppercase letters `A`..`Z` to lowercase `a`..`z` and leaves every other character unchanged.
 *
 * Non-ASCII characters (at or above U+0080), including unpaired units U+DC80..U+DCFF that stand for bytes
 * outside UTF-8, are never folded. When this text holds no character in `A`..`Z`, this instance is returned
 * unchanged without allocation. The walk is linear in [length].
 *
 * @return The ASCII-folded text, or `this` when no character lies in `A`..`Z`.
 */
public fun String.asciiFold(): String =
    if (none { it in 'A'..'Z' }) {
        this
    } else {
        buildString(length) {
            for (char in this@asciiFold) append(if (char in 'A'..'Z') char.lowercaseChar() else char)
        }
    }

/**
 * Maps the bytes of this canonical text ([StrVal.toByteArray]) to one character U+0000..U+00FF per byte.
 *
 * Pure ASCII text (every unit below U+0080) is returned unchanged without building a byte array. Well-formed
 * UTF-8 characters and unpaired units U+DC80..U+DCFF representing the same bytes produce identical results:
 * both `"é".byteString()` and `"\uDCC3\uDCA9".byteString()` give `"Ã©"`. The walk is linear in [length].
 *
 * @return One ISO-8859-1 character per byte, or `this` when every character is ASCII.
 */
public fun String.byteString(): String =
    if (all { it < '\u0080' }) {
        this
    } else {
        String(StrVal(this).toByteArray(), Charsets.ISO_8859_1)
    }

/**
 * Inverts every byte of this string value (`~b` for each byte `b`) and returns the exact [StrVal] of the
 * inverted bytes.
 *
 * Bytes outside UTF-8 participate as their exact byte values, and output bytes outside UTF-8 are preserved
 * as unpaired units U+DC80..U+DCFF via [ByteArray.strVal]. The walk is linear in the byte length.
 *
 * @return A [StrVal] holding the bitwise complement of each byte of this value.
 */
public fun StrVal.bytewiseNot(): StrVal {
    val source = toByteArray()
    return ByteArray(source.size) { source[it].toInt().inv().toByte() }.strVal
}

/**
 * Combines the bytes of this string value and [other] pairwise using [combine], returning the exact [StrVal]
 * of the resulting byte sequence.
 *
 * For each index common to both operands, [combine] receives the two unsigned byte values (`0..255`), and the
 * low eight bits of its result become the output byte. When [shorter] is `true`, the result stops at the
 * shorter byte length. When [shorter] is `false`, the result has the longer byte length and bytes beyond the
 * shorter operand are copied unchanged from the longer operand. The walk is linear in the byte lengths.
 *
 * @param other The right-hand string value.
 * @param shorter `true` to truncate to the shorter byte length, `false` to keep the longer operand's tail.
 * @param combine Pairwise byte operation on two unsigned bytes (`0..255`).
 * @return A [StrVal] holding the combined byte sequence, preserving bytes outside UTF-8.
 */
public inline fun StrVal.zipBytes(
    other: StrVal,
    shorter: Boolean,
    combine: (Int, Int) -> Int,
): StrVal {
    val left = toByteArray()
    val right = other.toByteArray()
    val size = if (shorter) minOf(left.size, right.size) else maxOf(left.size, right.size)
    val merged =
        ByteArray(size) { index ->
            when {
                index >= left.size -> right[index]
                index >= right.size -> left[index]
                else -> combine(left[index].toInt() and 0xFF, right[index].toInt() and 0xFF).toByte()
            }
        }
    return merged.strVal
}
