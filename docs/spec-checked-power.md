# commons-value — Checked power

`checkedPower` in `CheckedPower.kt` raises a signed 64-bit word to a non-negative power by square and multiply and stops at the first overflowing product. It owns no source-language rule: the caller supplies the completion and the overflow continuation, and the call returns what the one it runs returns. Its signature is listed in [design-conversions.md](design-conversions.md).

## Square and multiply

**Problem** — Given a base word `b` and an exponent `e`, produce `finishExact(b^e)` when every product of the computation fits a signed 64-bit word; otherwise produce `finishOverflow(scale, factor, remaining)` for the first product that does not fit, where `scale`, `factor` and `remaining` satisfy `b^e = scale * factor^remaining` and `scale` and `factor` are the doubles of the pending words.

**Steps**

1. Let `result` be 1, `factor` be `b` and `remaining` be `e`.
2. While `remaining` is at least 1:
   1. If `remaining` is odd, decrease it by 1. If `result * factor` overflows, produce `finishOverflow(result * factor, factor, remaining)` with the product and the factor taken as doubles. Otherwise set `result` to the product.
   2. If `remaining` is even, halve it. If `factor * factor` overflows, produce `finishOverflow(result, factor * factor, remaining)` with both taken as doubles. Otherwise set `factor` to the product.
3. Produce `finishExact(result)`.

**Overflow test** — A product of two words overflows exactly when its high word, the upper 64 bits of the 128-bit product, differs from the sign extension of its low word, the arithmetic right shift of the low word by 63. The test is `Math.multiplyHigh(a, b) != ((a * b) shr 63)`. A product equal to the minimum word does not overflow.

**Invariants**

- Before each loop test, `b^e = result * factor^remaining` in exact arithmetic, and `result` and `factor` are words.
- A completion function runs at most once, after which the call returns; the loop makes no call.
- An exponent below 1 never enters the loop and gives `finishExact(1)`.

**Termination** — Each iteration either decreases `remaining` by 1 and leaves it even, or halves it, so `remaining` is below its start after each step and the loop ends after at most `2 * log2(e) + 1` iterations.

**Complexity** — O(log e) time and O(1) space, with one overflow test per iteration. The inline declaration places the two lambdas in the caller, so the loop has no call and no allocation.

## Cases

| Call | Result |
|------|--------|
| base 3, exponent 4 | `finishExact(81)` |
| base 7, exponent 0 | `finishExact(1)` |
| base -2, exponent 63 | `finishExact(-2^63)` |
| base 2, exponent 63 | `finishOverflow(2^63, 2^32, 0)`, the last multiplication overflows |
| base 2^32, exponent 3 | `finishOverflow(2^32, 2^64, 1)`, a square overflows |
