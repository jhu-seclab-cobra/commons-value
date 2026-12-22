# commons-value — Checked power

`checkedPower` in `CheckedPower.kt` raises a signed 64-bit word to a non-negative power by square and multiply and stops at the first overflowing product. It owns no source-language rule: the caller supplies the completion and the overflow continuation, and the call returns what the one it runs returns. Its signature is listed in [design-conversions.md](design-conversions.md).

## Square and multiply

**Problem** — For a signed 64-bit base `b` and nonnegative exponent `e`, return `finishExact(b^e)` if every product fits a signed 64-bit word. At the first overflow, the pending exact values satisfy `b^e = scale * factor^remaining`. Return `finishOverflow(scale, factor, remaining)` with floating-point approximations of the scale and factor and the remaining integer exponent.

**Steps**

1. Let `result` be 1, `factor` be `b` and `remaining` be `e`.
2. While `remaining` is positive, choose exactly one of the following steps using its parity at the start of the iteration.
   1. If `remaining` is odd, decrease it by 1. If `result * factor` overflows, return `finishOverflow(result * factor, factor, remaining)` using double arithmetic for the product and a double for the factor. Otherwise set `result` to the product.
   2. Otherwise, halve `remaining`. If squaring `factor` overflows, return `finishOverflow(result, factor * factor, remaining)` using a double for the accumulator and double arithmetic for the square. Otherwise set `factor` to the square.
3. Return `finishExact(result)`.

**Overflow test** — A product of two words overflows exactly when its high word, the upper 64 bits of the 128-bit product, differs from the sign extension of its low word, the arithmetic right shift of the low word by 63. The test is `Math.multiplyHigh(a, b) != ((a * b) shr 63)`. A product equal to the minimum word does not overflow.

**Invariants**

- Before each loop test, `b^e = result * factor^remaining` in exact arithmetic, and `result` and `factor` are words.
- Exactly one completion runs. The call returns its result immediately, either at the first overflow inside the loop or after normal loop exit.
- An exponent below 1 never enters the loop and gives `finishExact(1)`.

**Termination** — For positive e, at most ⌊log₂ e⌋ halvings and ⌊log₂ e⌋ + 1 decrements occur. For e ≤ 0 the loop is skipped.

**Complexity** — Excluding the continuation, the loop uses O(1 + log₂(max(1, e))) time and O(1) space. Each iteration tests one product.

## Cases

| Call | Result |
|------|--------|
| base 3, exponent 4 | `finishExact(81)` |
| base 7, exponent 0 | `finishExact(1)` |
| base -2, exponent 63 | `finishExact(-2^63)` |
| base 2, exponent 63 | `finishOverflow(2^63, 2^32, 0)`, the last multiplication overflows |
| base 2^32, exponent 3 | `finishOverflow(2^32, 2^64, 1)`, a square overflows |
