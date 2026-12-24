package edu.jhu.cobra.commons.value

// Design: docs/design-conversions.md#checked-power-top-level-function

/**
 * Raises [base] to the non-negative power [exponent] by square and multiply on signed 64-bit words, and
 * hands the outcome to a completion function.
 *
 * Every product is checked for overflow. When no product overflows, the call gives [finishExact] of the
 * exact power. At the first product that overflows the call stops and gives [finishOverflow] of the three
 * values that still determine the power, which is `scale * factor^remaining`; `scale` and `factor` are
 * doubles. An exponent below 1 gives [finishExact] of 1. The call has no source-language rule: the caller
 * chooses the result type, and the rule for an overflow (a float, a saturated word, an error) is its
 * continuation.
 *
 * Both completion functions are inlined, and exactly one of them runs, once.
 *
 * @param base The base word.
 * @param exponent The power; a value below 1 is the empty product.
 * @param finishExact Receives the exact power when no product overflowed.
 * @param finishOverflow Receives `scale`, `factor` and `remaining` of the first overflowing product; the
 *   power equals `scale * factor^remaining`.
 * @return The result of the one completion function that ran.
 */
public inline fun <R> checkedPower(
    base: Long,
    exponent: Long,
    finishExact: (power: Long) -> R,
    finishOverflow: (scale: Double, factor: Double, remaining: Long) -> R,
): R {
    var result = 1L
    var factor = base
    var remaining = exponent
    while (remaining >= 1) {
        if (remaining % 2 != 0L) {
            remaining--
            if (multiplyOverflows(result, factor)) {
                return finishOverflow(result.toDouble() * factor.toDouble(), factor.toDouble(), remaining)
            }
            result *= factor
        } else {
            remaining /= 2
            if (multiplyOverflows(factor, factor)) {
                return finishOverflow(result.toDouble(), factor.toDouble() * factor.toDouble(), remaining)
            }
            factor *= factor
        }
    }
    return finishExact(result)
}

// The product of two words overflows exactly when its high word differs from the sign extension of its low word.
@PublishedApi
internal inline fun multiplyOverflows(
    left: Long,
    right: Long,
): Boolean = Math.multiplyHigh(left, right) != ((left * right) shr (Long.SIZE_BITS - 1))
