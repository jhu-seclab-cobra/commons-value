# commons-value — Ordered comparison

`OrderedComparison` and `firstDifference` in `OrderedComparison.kt` fold element-by-element comparison outcomes across an ordered sequence of keys. The declaration carries no source-language rule: the caller supplies the key sequence, the element comparator, and the outcome constructor for its result type implementing `OrderedComparison`.

## First difference

**Problem** — Given an ordered `Iterable` of keys `keys`, an outcome builder `result(order, canReturn, mayRaise)` and an element comparator `compare(key)` returning an `OrderedComparison`, fold the element outcomes in iteration order so that the first difference or non-returning outcome decides the comparison, an earlier unknown outcome masks a later stopping outcome, and the exceptional flag accumulates across every compared element.

**Steps**

1. Set `unknown` to `false` and `mayRaise` to `false`.
2. For each `key` in `keys`:
   1. Let `current` be `compare(key)`.
   2. Set `mayRaise` to `mayRaise || current.mayRaise`.
   3. If `!current.canReturn` or `current.order` is neither `null` nor `0`:
      1. If `unknown` is `true`, return `result(null, true, mayRaise)`.
      2. Otherwise return `result(current.order, current.canReturn, mayRaise)`.
   4. Set `unknown` to `unknown || (current.order == null)`.
3. Return `result(if (unknown) null else 0, true, mayRaise)`.

**Invariants**

- Call `compare` once per visited occurrence in iteration order, including repeated keys. Stop after the first nonreturning result or known nonzero order.
- `mayRaise` is `true` in the returned outcome exactly when at least one compared element had `mayRaise == true`.
- An element with `order == null` and `canReturn == true` does not stop iteration, because a later element may set `mayRaise == true` or stop iteration early; if a later element stops iteration, the earlier unknown keeps `order == null` and `canReturn == true`.
- An empty key sequence returns `result(0, true, false)` without calling `compare`.

**Termination** — The loop visits each element of `keys` at most once and ends on the first stopping element or at the end of `keys`.

**Complexity** — At most `n` calls to `compare` for a sequence of `n` keys, one call to `result`, and `O(1)` auxiliary space. Because `firstDifference` is inline, the loop allocates no closure object.

## Cases

| Element outcomes `(order, canReturn, mayRaise)` | Folded outcome | Keys compared |
|-------------------------------------------------|----------------|---------------|
| `(0, true, false)`, `(-1, true, false)`, `(1, true, false)` | `(-1, true, false)` | first 2 |
| `(0, true, false)`, `(null, false, true)`, `(1, true, false)` | `(null, false, true)` | first 2 |
| `(null, true, false)`, `(1, true, false)`, `(-1, true, false)` | `(null, true, false)` | first 2 |
| `(null, true, false)`, `(null, false, true)`, `(1, true, false)` | `(null, true, true)` | first 2 |
| `(0, true, true)`, `(-1, true, false)` | `(-1, true, true)` | both |
| `(0, true, false)`, `(0, true, false)` or empty | `(0, true, false)` | all |
| `(0, true, false)`, `(null, true, false)`, `(0, true, false)` | `(null, true, false)` | all |
