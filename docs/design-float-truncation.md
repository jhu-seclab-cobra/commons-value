# commons-value Design -- Float Truncation

Part of [commons-value design](design-primitive.md). Specifies `Double.truncatedIntVal()` in `FloatTruncation.kt`. It owns no source-language rule: a caller that decides when a float is converted to an integer does so itself. Its signature is listed in [design-conversions.md](design-conversions.md).

## Function

**`Double.truncatedIntVal(): IntVal?`** -- The `IntVal` of the value truncated toward zero when the value lies in the signed 64-bit range, and `null` otherwise.

- The lower bound -2^63 is inside; the upper bound 2^63 is outside.
- `NaN` and both infinities fail both comparisons and give `null`.
- Every double inside the range converts to a `Long` without overflow, so the result has no rounding beyond the truncation of the fraction.

## Cost

Two direct comparisons and one conversion per call; nothing is allocated beyond the result. `Number.isInLongRange` gives the same answer for every double but compares through `BigDecimal`, so this function does not call it.

## Cases

| Value | Result |
|-------|--------|
| `2.9` | `IntVal(2)` |
| `-2.9` | `IntVal(-2)` |
| `-2^63` | `IntVal(Long.MIN_VALUE)` |
| the largest double below 2^63 | `IntVal(9223372036854774784)` |
| `2^63` | `null` |
| `NaN`, `+Infinity`, `-Infinity` | `null` |
