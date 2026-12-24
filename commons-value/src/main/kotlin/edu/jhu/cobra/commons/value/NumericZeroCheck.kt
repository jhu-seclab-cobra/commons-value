package edu.jhu.cobra.commons.value

// Design: docs/design-primitive-operations.md#numeric-zero-check-iprimitivevaliszero

/**
 * Checks whether this [IPrimitiveVal] is the number zero.
 *
 * Returns `true` for [IntVal] with `core == 0L` and [FloatVal] with `core == 0.0` (including `-0.0`),
 * and `false` for every other primitive including `NaN`, nonzero numbers, strings, booleans, null,
 * and [Unsure]. Performs only a type check and primitive comparison without allocation.
 *
 * @return `true` if this value is integer zero or floating-point zero of either sign, `false` otherwise.
 */
public fun IPrimitiveVal.isZero(): Boolean =
    when (this) {
        is IntVal -> core == 0L
        is FloatVal -> core == 0.0
        else -> false
    }
