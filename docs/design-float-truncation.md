# commons-value Design -- Float Truncation

`Double.truncatedIntVal()` in `FloatTruncation.kt` converts a floating-point number when the caller requests truncation. See [truncation cases](#cases).

## Function

Code: `FloatTruncation.kt`

**`Double.truncatedIntVal(): IntVal?`** -- The `IntVal` of the value truncated toward zero when the value lies in the signed 64-bit range, and `null` otherwise.

- The lower bound -2^63 is inside; the upper bound 2^63 is outside.
- `NaN` satisfies neither comparison. Negative infinity fails the lower bound and positive infinity fails the upper bound. All three yield `null`.
- Every double inside the range converts to a `Long` without overflow, so the result has no rounding beyond the truncation of the fraction.

## Cost

The function makes at most two comparisons and converts only an in-range input. At −2⁶³ the direct check succeeds, but `Number.isInLongRange` compares the decimal rendering −9.223372036854776E18 with −9223372036854775808 and returns false.

## Caller Examples

```kotlin
val input = 2.9
val result = input.truncatedIntVal()
check(result == IntVal(2L))
```

## Cases

| Value | Result |
|-------|--------|
| `2.9` | `IntVal(2)` |
| `-2.9` | `IntVal(-2)` |
| `-2^63` | `IntVal(Long.MIN_VALUE)` |
| the largest double below 2^63 | `IntVal(9223372036854774784)` |
| `2^63` | `null` |
| `NaN`, `+Infinity`, `-Infinity` | `null` |
