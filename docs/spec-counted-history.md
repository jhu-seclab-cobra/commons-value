# Counted history

`CountedEntry` and `CountedHistory` layer counted key entries over the [Persistent list of trees](spec-trees.md). Costs exclude key equality and hash operations.

## Prepend

**Problem** — Given an earlier `CountedHistory<K>` or `null`, a key `K` and an integer count, produce a history with the new entry newest while preserving the earlier history.

**Steps**

1. Construct `CountedEntry(key, count)`.
2. Prepend the entry onto `before?.trees` via `StoredTreeLink.prepend`.
3. Return `CountedHistory(root, (before?.size ?: 0) + 1)`.

**Invariants** — Earlier trees are shared by identity and never modified. Prepending does not check whether `key` is already present, so repeated keys appear as distinct entries in `trees`.

**Termination** — Delegates to one `StoredTreeLink.prepend`, which inspects at most two leading links.

**Complexity** — O(1) time and O(1) allocated objects beyond `StoredTreeLink.prepend` (one `CountedEntry` and one `CountedHistory`), with no per-prepend callback and no copy of earlier entries.

## Build from a map

**Problem** — Given a `Map<K, Int>`, build a `CountedHistory<K>` whose oldest-to-newest entry order matches the map's iteration order.

**Steps**

1. Start with a null `StoredTreeLink<CountedEntry<K>>?` root.
2. For each `(key, count)` in `counted`, replace the root with `root.prepend(CountedEntry(key, count))`.
3. Return `CountedHistory(root, counted.size)`.

**Invariants** — The first map entry is prepended first and becomes the oldest entry in `trees`; the last map entry becomes the newest. An empty map yields a null root and `size` 0.

**Termination** — Iterates once over the finite map entries.

**Complexity** — For `n` map entries, O(n) time and O(n) space.

## Read oldest first

**Problem** — Recover a `Map<K, Int>` mapping each key to its count in oldest-first order.

**Steps**

1. Read `trees.newestFirst()` and view it in reverse order (oldest first).
2. Insert each entry's `key to count` into a fresh `LinkedHashMap` via `associateTo`.

**Invariants** — Distinct keys keep their exact oldest-first insertion order, so `CountedHistory.from(h.counted()) == h` when keys are distinct and stable and `h.size` equals the entry count. When a key appears more than once, `LinkedHashMap` keeps the position of its first (oldest) occurrence and overwrites its mapped value with the later (newer) entry's count.

**Termination** — Traverses the finite list returned by `newestFirst()` once.

**Complexity** — For `n` entries, O(n) time and O(n) space.

## Equality and hash code

**Problem** — Compare two histories by value and produce a matching hash code.

**Steps**

1. In `equals`, return `true` immediately when `this === other`.
2. Otherwise return `true` only when `other is CountedHistory<*>`, `size == other.size`, and `trees.newestFirst() == other.trees.newestFirst()`.
3. In `hashCode`, return `trees.newestFirst().hashCode()`.

**Invariants** — Two histories built by different prepend sequences with the same newest-first entry list and equal `size` are equal and share the same hash code. A history is unequal to any instance of another class. Neither operation invokes any caller callback beyond key equality and hashing.

**Termination** — Each operation traverses the [Persistent list of trees](glossary/glossary-values.md#persistent-list-of-trees) at most once per operand.

**Complexity** — Same-reference `equals` is O(1). Otherwise `equals` and `hashCode` take O(n) time and O(n) space for `n` entries.
