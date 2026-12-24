# commons-value Design -- Collection Types

Part of [commons-value design](design-primitive.md). Specifies the `ICollectionVal` sealed hierarchy.

---

## Design Overview

Public collection types in module commons-value implement ICollectionVal; mutable containers delegate to core and RangeVal stores immutable bounds. The copy algorithm is [structural copying](spec-copy.md).

## Class / Type Specifications

### ICollectionVal

Code: `ICollectionVal.kt`

**Responsibility:** Sealed interface for aggregate value types containing multiple values.

**State/Fields:** Inherits `core` from `IValue`.

---

### Mutable Collection Contract (ListVal, SetVal, MapVal)

- Each class implements the matching Kotlin mutable collection interface by delegating to `core`; all interface members and stdlib collection extensions apply. No hand-written re-implementations of interface members exist.
- The primary constructor adopts the supplied backing container. The caller and the Value see each other's mutations. Secondary constructors allocate a new outer container and share the supplied elements or map values. Use [structural copying](spec-copy.md) to obtain independent mutable descendants.
- `equals`/`hashCode` follow the JDK collection contract: a value equals any `List`/`Set`/`Map` with equal content (matching `AbstractList`/`AbstractSet`/`AbstractMap` semantics), so equality is symmetric with plain collections.
- No copy-returning `plus`/`minus` members: `+=` resolves to the stdlib `plusAssign` (in-place); copies are taken via the copying constructors or `deepCopy()`.
- A caller that retains fixed content must take private ownership of mutable descendants. A read-only interface cannot prevent mutation through other references. At such a boundary, return an independent copy on each public read of mutable content or capture an immutable record in the graph schema adapter.
- Mutable-element caveat (JDK set semantics): mutating a collection while it is an element of a `SetVal` corrupts membership. Documented, not enforced.
- Value graphs must stay acyclic. Construction permits cycles. See [copy depth checks](#open-gaps) and [buffer serialization limits](design-serializer.md#open-gaps).

---

### ListVal

Code: `ListVal.kt`

**Responsibility:** Mutable ordered Collection Value; `MutableList<IValue>` by delegation to `core`.

**State/Fields:**
- `core: ArrayList<IValue>` — The internal list storage.

**Constructors:**
- `ListVal(core: ArrayList<IValue>)` — Primary constructor.
- `ListVal()` — Empty list.
- `ListVal(size: Int)` — Pre-sized empty list.
- `ListVal(value: List<IValue>)` — Copy from list.
- `ListVal(vararg value: IValue)` — From varargs.

**Methods (own, beyond `MutableList`):**

| Method | Behavior | Input | Output | Errors |
|--------|----------|-------|--------|--------|
| `deepCopy()` | Recursive structural copy | — | `ListVal` | `IllegalArgumentException` if a mutable container exceeds [the depth limit](#open-gaps), including in a cycle |

`subList` keeps the `MutableList` contract: a live view backed by this list.

---

### SetVal

Code: `SetVal.kt`

**Responsibility:** Mutable insertion-ordered set value; `MutableSet<IValue>` by delegation to `core`.

**State/Fields:**
- `core: LinkedHashSet<IValue>` — The internal set storage (preserves insertion order).

**Constructors:**
- `SetVal(core: LinkedHashSet<IValue>)` — Primary constructor.
- `SetVal()` — Empty set.
- `SetVal(size: Int)` — Pre-sized empty set.
- `SetVal(value: Collection<IValue>)` — Copy from collection.
- `SetVal(vararg value: IValue)` — From varargs.
- `SetVal(values: Sequence<IValue>)` — From sequence.

**Methods (own, beyond `MutableSet`):**

| Method | Behavior | Input | Output | Errors |
|--------|----------|-------|--------|--------|
| `deepCopy()` | Recursive structural copy | — | `SetVal` | `IllegalArgumentException` if a mutable container exceeds [the depth limit](#open-gaps), including in a cycle |

---

### MapVal

Code: `MapVal.kt`

**Responsibility:** Mutable string-keyed map value; `MutableMap<String, IValue>` by delegation to `core`.

**State/Fields:**
- `core: LinkedHashMap<String, IValue>` — A supplied `LinkedHashMap` retains its iteration policy. Constructors that allocate the backing map use insertion order.

**Constructors:**
- `MapVal(core: LinkedHashMap<String, IValue>)` — Primary constructor.
- `MapVal()` — Empty map.
- `MapVal(size: Int)` — Pre-sized empty map.
- `MapVal(value: Map<String, IValue>)` — Copy from map.
- `MapVal(vararg value: Pair<String, IValue>)` — From vararg pairs.
- `MapVal(values: Sequence<Pair<String, IValue>>)` — From sequence.
- `MapVal(values: List<Pair<String, IValue>>)` — From list of pairs.

**Methods (own, beyond `MutableMap`):**

| Method | Behavior | Input | Output | Errors |
|--------|----------|-------|--------|--------|
| `deepCopy()` | Recursive structural copy | — | `MapVal` | `IllegalArgumentException` if a mutable container exceeds [the depth limit](#open-gaps), including in a cycle |

`keys`/`values`/`entries` are the `MutableMap` properties; `MapVal` declares no function forms of them and no copy-returning `plus`/`minus`.

---

### RangeVal

Code: `RangeVal.kt`

**Responsibility:** Represents an inclusive integer range as a Collection Value.

**State/Fields:**
- `start: IntVal` -- Starting value of the range.
- `endInclusive: IntVal` -- Ending value of the range (inclusive).
- `core: List<IntVal>` -- Computed property returning `listOf(start, endInclusive)`.

**Constructors:**
- `RangeVal(start: IntVal, endInclusive: IntVal)` -- Primary constructor.
- `RangeVal(start: Long, endInclusive: Long)` -- Secondary constructor converting Longs to IntVal.
- `RangeVal(start: Number, endInclude: Number)` -- Secondary constructor converting Numbers to IntVal.

**Methods:**

| Method | Behavior | Input | Output | Errors |
|--------|----------|-------|--------|--------|
| `contains(num: Number)` | Compare integer primitives directly. Reject nonfinite floating inputs and compare finite ones by decimal value after conversion to `Double`. Parse other numbers from their decimal text. | `num: Number` | `Boolean` | `NumberFormatException` for a custom Number with a nonnumeric rendering |
| `contains(num: Long)` | Checks if long is within range | `num: Long` | `Boolean` | -- |
| `contains(num: IntVal)` | Checks if IntVal is within range | `num: IntVal` | `Boolean` | -- |
| `contains(range: RangeVal)` | Checks if sub-range is fully contained | `range: RangeVal` | `Boolean` | -- |
| `infix before(range: RangeVal)` | Checks if this range ends strictly before other starts (`last < range.first`; a shared boundary point is not before) | `range: RangeVal` | `Boolean` | -- |
| `infix after(range: RangeVal)` | Checks if this range starts strictly after other ends (`first > range.last`; a shared boundary point is not after) | `range: RangeVal` | `Boolean` | -- |
| `plus(range: RangeVal)` | Use the lesser start and greater end. For ordered bounds this covers both intervals and any gap between them. | `range: RangeVal` | `RangeVal` | -- |
| `map(transform)` | Transforms start and end values | `transform: (IntVal) -> R` | `List<R>` | -- |

**Properties:**
- `first: Long` -- Start of range (delegates to `start.core`).
- `last: Long` -- End of range inclusive (delegates to `endInclusive.core`).

## Caller Examples

```kotlin
val original = ListVal(IntVal(1L))
val copy = original.deepCopy()
check(copy !== original && copy.single() == IntVal(1L))
```

## Exception / Error Types

See [the shared error contract](design-conversions.md#exception--error-types) for construction, conversion and material failures.

## Open Gaps

- **Boundary ownership cost.** How much memory do [capture and comparison](performance.md#boundary-ownership) allocate and retain as the number of shared descendants and their expanded size vary?

- The [copy depth limit](spec-copy.md#steps) applies to every Value occurrence. The `ListVal`, `SetVal` and `MapVal` overrides check their depth, but `IValue.deepCopy(depth)` returns a Primitive Value or `RangeVal` unchanged even at depth 1001 beneath a container at depth 1000.
- **Grouping of joins.** The bounded join specification states “When `generalize` and `normalizeTypes` are idempotent and `combineSummary` is associative, commutative and idempotent with `plainSummary` absorbing, `join` is associative, commutative and idempotent and returns the same result in every grouping and input order.” Take three `Unknown` inputs with type sets `{a}`, `{a}` and `{b}`. Use identity generalization, Boolean OR with `plainSummary = true` and an idempotent normalization that maps only `{a}` to the empty set. In `BoundedJoin.kt:47-63`, joining the first two inputs gives an empty type set, so the last join yields `{b}`. Joining the last two first or all three at once yields `{a,b}`. What property of normalization under union would justify the guarantee in `spec-bounded-join.md:39`?
