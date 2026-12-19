# Counted history

## Design Overview

The public classes `CountedEntry` and `CountedHistory` in `edu.jhu.cobra.commons.value` store an immutable counted history of keys over the [Persistent list of trees](design-trees.md) (`StoredTreeLink`). They live outside the sealed `IValue` hierarchy and name no source language, graph type or analysis stage. [Prepend, map construction, oldest-first read and equality](spec-counted-history.md) specify their behavior and complexity.

## Class / Type Specifications

- `CountedEntry<out K>(key: K, count: Int)` (`CountedEntry.kt`) is an immutable value pair holding one key and one integer count with structural equality and hash code.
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
