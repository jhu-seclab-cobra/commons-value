package edu.jhu.cobra.commons.value

// Design: docs/design-byte-operations.md#literal-runs

/**
 * Merges consecutive literal elements of [parts] into the canonical text of their joined bytes, drops an
 * empty literal run beside another element, and returns a single empty literal when no element remains.
 *
 * [literalText] returns the text of a literal element or `null` for a non-literal element. Consecutive
 * literal texts are joined and canonicalized via [StrVal.core] so adjacent bytes that form a valid UTF-8
 * sequence (such as `"\uDCC3"` followed by `"\uDCA9"`) merge into that character (`"é"`), then wrapped by
 * [makeLiteral]. Non-literal elements are preserved in place. The walk is linear in the input size.
 *
 * @param parts Input sequence of literal and non-literal elements.
 * @param literalText Returns the literal text of an element, or `null` when the element is not a literal.
 * @param makeLiteral Builds a literal element from canonical text.
 * @return A canonical list with no adjacent literals and no stray empty literal beside another element.
 */
public fun <T> mergeLiteralRuns(
    parts: List<T>,
    literalText: (T) -> String?,
    makeLiteral: (String) -> T,
): List<T> {
    val merged = mutableListOf<T>()
    val run = StringBuilder()
    for (part in parts) {
        val text = literalText(part)
        if (text != null) {
            run.append(text)
            continue
        }
        flushLiteral(merged, run, makeLiteral)
        merged += part
    }
    flushLiteral(merged, run, makeLiteral)
    return merged.ifEmpty { listOf(makeLiteral("")) }
}

private fun <T> flushLiteral(
    merged: MutableList<T>,
    run: StringBuilder,
    makeLiteral: (String) -> T,
) {
    if (run.isEmpty()) return
    merged += makeLiteral(StrVal(run.toString()).core)
    run.setLength(0)
}

/**
 * Reports whether the bytes of this canonical text match [parts], where each literal part (non-null
 * [literalText]) matches its exact bytes ([String.byteString]) and each gap (`null` [literalText]) matches
 * any byte sequence, including the empty sequence.
 *
 * When [parts] is empty, only the empty string matches. When [parts] has one element, a sole literal must
 * match the entire byte sequence and a sole gap matches any text. When [parts] has two or more elements, a
 * leading literal anchors the start, a trailing literal anchors the end without overlapping the start, and
 * each interior literal takes its earliest non-overlapping match within the remaining slice. Adjacent literal
 * parts without an intervening gap are rejected with [IllegalArgumentException] (merge with [mergeLiteralRuns]
 * first). The walk is linear in the number of parts and advances monotonically across the target bytes.
 *
 * @param parts Sequence of literal parts separated by gaps.
 * @param literalText Pure projection returning a literal part's text, or `null` for a gap.
 * @return `true` if the bytes of this text satisfy the pattern, `false` otherwise.
 * @throws IllegalArgumentException if two literal parts appear adjacent without a gap between them.
 */
public fun <T> String.matchesLiteralParts(
    parts: List<T>,
    literalText: (T) -> String?,
): Boolean {
    requireSeparatedLiterals(parts, literalText)
    if (parts.isEmpty()) return isEmpty()
    if (parts.size == 1) {
        val only = literalText(parts[0])
        return only == null || only.byteString() == byteString()
    }
    val lead = literalText(parts.first())?.byteString().orEmpty()
    val trail = literalText(parts.last())?.byteString().orEmpty()
    val bytes = byteString()
    val end = bytes.length - trail.length
    if (end < lead.length || !bytes.startsWith(lead) || !bytes.endsWith(trail)) return false
    return matchesInteriorParts(bytes, parts, literalText, start = lead.length, end = end)
}

private fun <T> requireSeparatedLiterals(
    parts: List<T>,
    literalText: (T) -> String?,
) {
    var previousLiteral = false
    for (part in parts) {
        val isLiteral = literalText(part) != null
        require(!(previousLiteral && isLiteral)) {
            "Adjacent literal parts must be merged before matching"
        }
        previousLiteral = isLiteral
    }
}

private fun <T> matchesInteriorParts(
    bytes: String,
    parts: List<T>,
    literalText: (T) -> String?,
    start: Int,
    end: Int,
): Boolean {
    var cursor = start
    for (index in 1 until parts.lastIndex) {
        val literal = literalText(parts[index]) ?: continue
        val text = literal.byteString()
        val match = bytes.indexOf(text, startIndex = cursor)
        if (match < 0 || match + text.length > end) return false
        cursor = match + text.length
    }
    return true
}
