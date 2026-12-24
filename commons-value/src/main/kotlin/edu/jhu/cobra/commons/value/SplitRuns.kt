package edu.jhu.cobra.commons.value

// Design: docs/design-split-runs.md#function

/**
 * Splits [items] into parts by splitting each text item at matches of [separator], keeping opaque items whole in
 * the current part, and builds one result per part with [assemble].
 *
 * One part exists before the first item. For each item in [items], [textOf] is called once: when it returns `null`,
 * the item is appended unchanged to the current part; otherwise the text is split by [String.split] with
 * [separator], the first piece is wrapped with [textItem] and appended to the current part, and each subsequent piece
 * starts a new part with `textItem(piece)`. Every piece (including the first and empty pieces) passes through
 * [textItem] without merging, trimming, or dropping. After all items are scanned, [assemble] runs once per part in
 * order on a newly allocated list.
 *
 * @param items Input sequence of text and opaque items.
 * @param textOf Returns the text of an item, or `null` for an opaque item kept whole.
 * @param textItem Builds an item from a split text piece.
 * @param separator Regular expression at whose matches text items split.
 * @param assemble Builds one output value from the items of one part.
 * @return A new list containing the assembled result for each part in order.
 */
public inline fun <S, P> splitTextRuns(
    items: List<S>,
    textOf: (S) -> String?,
    textItem: (String) -> S,
    separator: Regex,
    assemble: (List<S>) -> P,
): List<P> {
    val parts = mutableListOf(mutableListOf<S>())
    for (item in items) {
        val text = textOf(item)
        if (text == null) {
            parts.last() += item
            continue
        }
        val pieces = text.split(separator)
        parts.last() += textItem(pieces.first())
        for (index in 1..<pieces.size) {
            parts += mutableListOf(textItem(pieces[index]))
        }
    }
    return parts.map { assemble(it) }
}
