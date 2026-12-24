package edu.jhu.cobra.commons.value

// Design: docs/design-primitive-operations.md#binary-conversion-computeconverted

/**
 * Converts [left] and then [right] with [convert], and applies [op] only when both conversions succeed.
 *
 * Returns `null` when either conversion yields `null`, without invoking [op]. Both [convert] and [op]
 * are inlined into the caller, so the call allocates no closure object.
 *
 * @param left The left [IPrimitiveVal] operand.
 * @param right The right [IPrimitiveVal] operand.
 * @param convert Converts each [IPrimitiveVal] operand to [T], or returns `null` on failure.
 * @param op Combines the two converted operands when both conversions succeed.
 * @return The result of [op], or `null` when either conversion yields `null`.
 */
public inline fun <T : IPrimitiveVal> computeConverted(
    left: IPrimitiveVal,
    right: IPrimitiveVal,
    convert: (IPrimitiveVal) -> T?,
    op: (T, T) -> IPrimitiveVal?,
): IPrimitiveVal? {
    val first = convert(left)
    val second = convert(right)
    return if (first == null || second == null) null else op(first, second)
}
