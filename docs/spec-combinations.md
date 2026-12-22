# commons-value — Combinations

`forEachCombination` in `Combinations.kt` enumerates the combinations that take one element from each list in an ordered list of groups, one combination at a time. It owns no source-language rule: the caller supplies the element lists and handles each delivered tuple.

## Enumeration

**Problem** — Given a list `groups` of `k` element lists `G_0, ..., G_{k-1}` and an action `action`, invoke `action` once for each tuple `(x_0, ..., x_{k-1})` with `x_i` in `G_i`, in lexicographic index order where the rightmost position advances fastest.

**Steps**

1. If any list in `groups` is empty, return without calling `action`.
2. Allocate an integer counter array `indices` of length `k`, initialized to zeros.
3. Repeat:
   1. Build a fresh list holding `groups[i][indices[i]]` for each `i` from `0` to `k - 1`, and invoke `action` with it.
   2. Set `position` to `k - 1`. While `position >= 0` and incrementing `indices[position]` reaches `groups[position].size`, reset `indices[position]` to `0` and decrease `position` by `1`.
   3. If `position < 0`, return.

**Invariants**

- Before each invocation of `action`, `0 <= indices[i] < groups[i].size` holds for every `i`.
- Each tuple delivered to `action` is a newly allocated list, independent of later iterations.
- When `groups` is empty (`k = 0`), `action` runs once with an empty list and the loop ends at Step 3.3.
- Because `forEachCombination` is inline, a non-local return inside `action` stops enumeration immediately without building later tuples.

**Termination** — Each iteration increments the mixed-radix counter `indices` by 1 until carry propagates past position 0, so the loop executes `|G_0| * ... * |G_{k-1}|` times (or 0 times when any group is empty, or 1 time when `k = 0`).

**Complexity** — For `k` groups with `N` combinations, constant-time indexing gives O(k + N(k + 1)) time excluding the action. Include index access costs for other lists. The counter and current tuple use O(k + 1) auxiliary space.

## Cases

| Input `groups` | Delivered tuples |
|----------------|------------------|
| `[["a", "b"], ["1", "2"]]` | `["a", "1"]`, `["a", "2"]`, `["b", "1"]`, `["b", "2"]` |
| `[[], [1, 2]]` or `[[1], []]` | none |
| `[]` | `[]` (one empty tuple) |
| `[[1, 2], [10, 20, 30]]`, early return after 2nd | `[1, 10]`, `[1, 20]` |
