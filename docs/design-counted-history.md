# Counted history

## Design Overview

A counted history records key and count pairs in a [Persistent list of trees](glossary/glossary-values.md#persistent-list-of-trees). Repeated keys retain separate entries.

`CountedEntry` and `CountedHistory` are outside the sealed `IValue` hierarchy. See [operations and complexity](spec-counted-history.md).

## Class / Type Specifications

Code: `CountedEntry.kt`, `CountedHistory.kt`

- `CountedEntry<out K>(key: K, count: Int)` stores a key reference and a count. The caller keeps the key stable while any version uses it. Equality and hashing use both fields.
- `CountedHistory<K>(trees: StoredTreeLink<CountedEntry<K>>?, size: Int)` (`CountedHistory.kt`) is an immutable history over a nullable persistent list of trees root `trees` and an entry count `size`. A null `trees` root with `size` 0 denotes the empty history. Both properties and the primary constructor are public so callers can inspect sharing by identity or wrap `StoredTreeLink` observers.

## Function Specifications

| Operation | Input and result |
|-----------|------------------|
| `CountedHistory.prepend(before: CountedHistory<K>?, key: K, count: Int)` | Returns a new history whose `trees` root prepends `CountedEntry(key, count)` onto `before?.trees` via `StoredTreeLink.prepend` and whose `size` is `(before?.size ?: 0) + 1`. Leaves `before` unchanged and shares its trees by identity. Does not deduplicate `key`. |
| `CountedHistory.from(counted: Map<K, Int>)` | Prepends each `(key, count)` pair in the map's iteration order so that the first map entry is the oldest, with `size = counted.size`. An empty map produces a null root and `size` 0. |
| `CountedHistory.counted()` | Returns a `Map<K, Int>` in oldest-first order by reversing `trees.newestFirst()` into a `LinkedHashMap`. For a repeated key, the newer entry's count replaces the earlier one while the key keeps the position of its first occurrence. |
| `CountedHistory.equals(other: Any?)` | True for the same instance, or another `CountedHistory` with equal `size` and equal `trees.newestFirst()` lists. |
| `CountedHistory.hashCode()` | Returns `trees.newestFirst().hashCode()`. |

## Exception / Error Types

`prepend` and `from` propagate `IllegalStateException` from `StoredTreeLink.prepend` if joining two leading trees would overflow integer weight capacity.

## Caller Examples

```kotlin
import edu.jhu.cobra.commons.value.CountedHistory

val first = CountedHistory.prepend(null, "a", 1)
val second = CountedHistory.prepend(first, "b", 2)
check(second.counted() == linkedMapOf("a" to 1, "b" to 2))
check(second == CountedHistory.from(second.counted()))
```
