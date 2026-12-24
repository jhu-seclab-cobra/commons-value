package edu.jhu.cobra.commons.value

// Design: docs/design-sequences.md#firstdifferencekeys-result-compare

/**
 * The outcome of comparing one element in an ordered sequence: a three-way [order] (negative, zero, positive, or
 * null when unknown), whether normal execution [canReturn], and whether the comparison [mayRaise] an exception.
 */
public interface OrderedComparison {
    public val order: Int?
    public val canReturn: Boolean
    public val mayRaise: Boolean
}

/**
 * Folds the element comparisons of [keys] in iteration order.
 *
 * The first element whose comparison either cannot return or yields a nonzero [OrderedComparison.order] decides the
 * fold and stops iteration. When an earlier element had a null [OrderedComparison.order], that unknown outcome masks
 * a later difference or non-returning element, leaving `order` null and `canReturn` true. When every element is
 * equal (`order == 0` and `canReturn`), the fold yields `order = 0` and `canReturn = true`; when any element was
 * unknown and none stopped the fold, it yields `order = null` and `canReturn = true`. The
 * [OrderedComparison.mayRaise] flag accumulates by logical OR across every element that was compared.
 *
 * @param keys The elements to compare in order.
 * @param result Builds the folded outcome from `(order, canReturn, mayRaise)`.
 * @param compare Compares one element.
 * @return The folded comparison outcome.
 */
public inline fun <K, R : OrderedComparison> firstDifference(
    keys: Iterable<K>,
    result: (order: Int?, canReturn: Boolean, mayRaise: Boolean) -> R,
    compare: (K) -> R,
): R {
    var unknown = false
    var mayRaise = false
    for (key in keys) {
        val current = compare(key)
        mayRaise = mayRaise || current.mayRaise
        if (!current.canReturn || (current.order != null && current.order != 0)) {
            return if (unknown) {
                result(null, true, mayRaise)
            } else {
                result(current.order, current.canReturn, mayRaise)
            }
        }
        unknown = unknown || current.order == null
    }
    return result(if (unknown) null else 0, true, mayRaise)
}
