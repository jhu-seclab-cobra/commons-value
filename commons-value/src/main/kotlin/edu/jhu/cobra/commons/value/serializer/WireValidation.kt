package edu.jhu.cobra.commons.value.serializer

import edu.jhu.cobra.commons.value.IValue
import edu.jhu.cobra.commons.value.StrVal
import edu.jhu.cobra.commons.value.hasSurrogatePairAt
import edu.jhu.cobra.commons.value.indexOfByteOutsideUtf8
import edu.jhu.cobra.commons.value.isByteOutsideUtf8
import java.nio.BufferUnderflowException
import java.nio.charset.CharacterCodingException

// Design: docs/design-serializer.md#wirevalidation-validation-helpers

/** This string, or IllegalArgumentException for an unpaired surrogate, which UTF-8 transcoding would replace. */
internal fun String.requireWellFormedUtf16(): String {
    var index = 0
    while (index < length) {
        // Single mask-compare per char: 0xD800..0xDFFF are exactly the chars with these five bits.
        if (this[index].code and 0xF800 == 0xD800) return requireSurrogatesPaired(from = index)
        index++
    }
    return this
}

// Pairing check from the first surrogate onward; runs only for strings that contain surrogates.
private fun String.requireSurrogatesPaired(from: Int): String {
    var index = from
    while (index < length) {
        val char = this[index]
        if (char.isHighSurrogate()) {
            require(hasSurrogatePairAt(index)) {
                "Unpaired high surrogate at index $index"
            }
            index += 2
        } else {
            require(!char.isLowSurrogate()) { "Unpaired low surrogate at index $index" }
            index++
        }
    }
    return this
}

/** Whether the string holds an unpaired unit U+DC80..U+DCFF, which selects the [Type.STR_BYTES] tag. */
internal fun StrVal.holdsByteOutsideUtf8(): Boolean = core.indexOfByteOutsideUtf8() >= 0

/** The tag written for this string; IllegalArgumentException for an unpaired surrogate outside U+DC80..U+DCFF. */
internal fun StrVal.stringTag(): Type {
    var holdsByte = false
    var index = 0
    while (index < core.length) {
        val char = core[index]
        when {
            core.hasSurrogatePairAt(index) -> {
                index++
            }

            char.isByteOutsideUtf8() -> {
                holdsByte = true
            }

            else -> {
                require(!char.isSurrogate()) { "Unpaired surrogate at index $index outside U+DC80..U+DCFF" }
            }
        }
        index++
    }
    return if (holdsByte) Type.STR_BYTES else Type.STR
}

/** This string, or IllegalArgumentException when a `Str` payload holds a byte outside UTF-8. */
internal fun StrVal.requireWellFormedUtf8(): StrVal {
    require(!holdsByteOutsideUtf8()) { "${Type.STR} payload is not well-formed UTF-8" }
    return this
}

/** This string, or IllegalArgumentException when a `StrB` payload is well-formed UTF-8. */
internal fun StrVal.requireByteOutsideUtf8(): StrVal {
    require(holdsByteOutsideUtf8()) { "${Type.STR_BYTES} payload is well-formed UTF-8: expected ${Type.STR}" }
    return this
}

/** Runs [block] and rethrows its decoding failures as [ValFormatException] with the failure as cause. */
internal inline fun <T> decodeMaterial(block: () -> T): T =
    try {
        block()
    } catch (e: ValFormatException) {
        throw e
    } catch (e: BufferUnderflowException) {
        throw ValFormatException("Truncated material", e)
    } catch (e: NumberFormatException) {
        throw ValFormatException("Unparsable number in material", e)
    } catch (e: CharacterCodingException) {
        throw ValFormatException("Malformed UTF-8 in material", e)
    } catch (e: IllegalArgumentException) {
        throw ValFormatException(e.message ?: "Malformed material", e)
    }

/** [size] when it lies in 0..[remaining]; IllegalArgumentException naming [context] otherwise. */
internal fun checkSizePrefix(
    size: Int,
    remaining: Int,
    context: String,
): Int {
    require(size in 0..remaining) { "Invalid $context $size: expected 0..$remaining" }
    return size
}

/** [value] as a [T]; IllegalArgumentException naming [context] when it is not one. */
internal inline fun <reified T : IValue> requireDecodedType(
    value: IValue,
    context: String,
): T {
    require(value is T) { "Invalid $context: expected ${T::class.simpleName}, got $value" }
    return value
}
