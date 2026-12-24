package edu.jhu.cobra.commons.value

// Design: docs/design-sequences.md#storedvalueorder

/**
 * A total order on absent values, [IntVal], [StrVal] and [ListVal], for choosing one existing value among several
 * without re-encoding it.
 *
 * Values compare by kind first: absent (`null`), then integer, then text, then list. Values of one kind compare by
 * their content: integers by number, text by [String.compareTo] of the canonical text, and lists by the first
 * unequal pair of elements, then by size. The same reference compares equal without reading it. Any other
 * [IValue] is rejected with [IllegalStateException] when it is read.
 *
 * The order is consistent with `equals` on the accepted kinds. Comparing two lists makes one direct comparison per
 * common element and recurses only into nested lists, so the call depth is the nesting depth of the shared prefix.
 */
public object StoredValueOrder : Comparator<IValue?> {
    override fun compare(
        left: IValue?,
        right: IValue?,
    ): Int {
        if (left === right) return 0
        val kinds = kind(left).compareTo(kind(right))
        if (kinds != 0) return kinds
        return when (left) {
            is IntVal -> left.core.compareTo((right as IntVal).core)
            is StrVal -> left.core.compareTo((right as StrVal).core)
            is ListVal -> compareLists(left, right as ListVal)
            else -> 0
        }
    }

    private fun compareLists(
        left: ListVal,
        right: ListVal,
    ): Int {
        for (index in 0 until minOf(left.size, right.size)) {
            val compared = compare(left[index], right[index])
            if (compared != 0) return compared
        }
        return left.size.compareTo(right.size)
    }

    private fun kind(value: IValue?): Kind =
        when (value) {
            null -> Kind.ABSENT
            is IntVal -> Kind.INTEGER
            is StrVal -> Kind.TEXT
            is ListVal -> Kind.LIST
            else -> error("Unexpected stored value $value")
        }

    private enum class Kind { ABSENT, INTEGER, TEXT, LIST }
}
