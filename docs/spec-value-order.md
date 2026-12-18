# Structural order of stored values

`StoredValueOrder` is one public `Comparator<IValue?>` in package `edu.jhu.cobra.commons.value`. It orders absent values, [IntVal](glossary/glossary-values.md), [StrVal](glossary/glossary-values.md) and [ListVal](glossary/glossary-values.md) so that a consumer can choose one existing value among several without re-encoding it. The order names no source language and reads no field of a consumer.

## Compare

**Problem** — Given two values, each absent (`null`), an `IntVal`, a `StrVal` or a `ListVal`, return a negative number, zero or a positive number for left below, equal to or above right.

**Steps**

1. If both operands are the same reference, return zero without reading them.
2. Rank each operand by kind: absent below integer below text below list. Read the left operand first. An operand of any other kind stops the comparison with `IllegalStateException`, message `Unexpected stored value <value>`.
3. If the ranks differ, return the comparison of the ranks.
4. For two integers return the comparison of their `core` numbers. For two texts return `String.compareTo` of their `core` canonical text, which compares UTF-16 units.
5. For two lists compare the elements at each index below the smaller size by Step 1 to Step 5 and return the first nonzero result. When every common element is equal, return the comparison of the two sizes.

**Invariants** — The order is total and transitive on the accepted kinds: kind rank decides across kinds, and each kind order is total. For the accepted kinds two values compare as zero exactly when they are equal, because list equality is element-wise and sizes equal after a common prefix of equal elements. Lists order as the lexicographic order of their elements, and a proper prefix is below its extensions.

**Termination** — Step 5 recurses into an element only when both operands at that index are lists, and the recursion depth is bounded by the nesting depth of the shared prefix. A cyclic list is outside the accepted input, as `deepCopy` already rejects it.

**Complexity** — For two lists of n and m elements without nesting the comparison makes at most min(n, m) element comparisons, each O(1) for an integer and O(k) for a text of k units. A nested list adds the cost of its own comparison once. Auxiliary space is the call depth.

## Errors

| Input | Result |
|-------|--------|
| Any operand of another kind, such as `FloatVal`, `NullVal` or `MapVal`, in a pair of different references | `IllegalStateException` |
| The same reference twice, whatever its kind | Zero |
