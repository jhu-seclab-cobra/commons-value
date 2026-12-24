package edu.jhu.cobra.commons.value

// Design: docs/design-float-truncation.md#function

/**
 * The [IntVal] of this value truncated toward zero, or `null` when the value lies outside the signed 64-bit range.
 *
 * The range includes [Long.MIN_VALUE] (-2^63) and excludes 2^63, so every double the range holds converts
 * exactly to a [Long]. `NaN` and both infinities are outside the range. The check is two direct comparisons
 * and allocates nothing beyond the result, unlike [isInLongRange].
 *
 * @return The truncated [IntVal], or `null` when the value is outside the range.
 */
public fun Double.truncatedIntVal(): IntVal? =
    if (this >= Long.MIN_VALUE.toDouble() && this < Long.MAX_VALUE.toDouble()) toLong().intVal else null
