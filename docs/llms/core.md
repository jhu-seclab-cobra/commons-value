# Value Types

> Sealed type hierarchy for language-agnostic intermediate representation values.

## Quick Start

```kotlin
import edu.jhu.cobra.commons.value.IntVal
import edu.jhu.cobra.commons.value.ListVal
val value = ListVal(IntVal(1L))
val copy = value.deepCopy()
copy.single()
```

## API

### Sealed Interfaces

- **`IValue`** -- Root sealed interface with `val core: Any?`. `deepCopy(): IValue` returns an equal value with independent mutable containers. Keep every occurrence at depth 1000 or less, counting the root as zero. `deepCopy()` throws `IllegalArgumentException` for deeper mutable containers and cycles but can return [immutable leaves at depth 1001](../design-collection.md#open-gaps).
- **`IPrimitiveVal : IValue, Comparable<IPrimitiveVal>`** — `compareTo` can return zero for unequal values. See [comparison rules](../design-primitive.md#iprimitiveval).
- **`ICollectionVal : IValue`** -- Sealed interface for Collection Value instances.

### Primitive Types

- **`StrVal(core: String)`** -- String Value standing for a byte sequence. The constructor canonicalizes `core`: each well-formed UTF-8 sequence of the bytes is its character, and each other byte `XX` is the unpaired unit U+DCXX; an unpaired surrogate outside U+DC80..U+DCFF stays, and its bytes are its generalized UTF-8 form. Default constructor creates empty string. Byte view: `toByteArray()`, inverse `ByteArray.strVal` for a value without such a surrogate; `String.indexOfByteOutsideUtf8(startIndex)` finds the next unpaired unit U+DC80..U+DCFF, reading a surrogate pair as one character. Text methods: `startsWith(String)`, `substringAfter(String)`, `substringBefore(String)`, `contains(String)`, `uppercase()`, `lowercase()`, `trim()`, `equals(String, ignoreCase)`, `equals(IPrimitiveVal, ignoreCase)`, `length`, `get(Int)`, `get(IntVal)`.
- **`IntVal(core: Long)`** -- Integer Value. Stores `Long` internally. Default constructor creates `0L`. Methods: `toInt()`, `toDouble()`, `toFloat()`, `compareTo(Int)`, `compareTo(Long)`. Extension constructors: `Int.intVal`, `Long.intVal`, `Short.intVal`, `Byte.intVal`, `String.intVal`.
- **`FloatVal(core: Double)`** -- Floating-point Value. Stores `Double` internally. Default constructor creates `0.0`. Methods: `toIntVal()`, `toInt()`, `toLong()`, `toFloat()`, `compareTo(Double)`. Extension constructors: `Double.floatVal`, `Float.floatVal`, `String.floatVal`.
- **`BoolVal`** -- The boolean form of Primitive Value. The constructor is private. Obtain either singleton with `BoolVal(true)`, `BoolVal(false)`, `BoolVal.T` or `BoolVal.F`. Query it with `isTrue()` or `isFalse()`.
- **`NullVal`** -- Singleton data object. `core` is always `null`.
- **`Unsure`** -- Enum for unknown-but-typed values. Entries: `ANY`, `STR`, `NUM`, `BOOL`. Factory: `Unsure.new(String): Unsure?`, `Unsure.new(IPrimitiveVal): Unsure`, `Unsure.new<T>(): Unsure`. Operator: `String in Unsure`.

### Collection Types

- **`ListVal(core: ArrayList<IValue>) : MutableList<IValue>`** -- Mutable ordered list delegating to `core`; the full `MutableList` API and stdlib collection extensions apply. Constructors: `ListVal()`, `ListVal(size: Int)`, `ListVal(List<IValue>)`, `ListVal(vararg IValue)`. Override: `deepCopy(): ListVal`.
- **`SetVal(core: LinkedHashSet<IValue>) : MutableSet<IValue>`** -- Mutable insertion-ordered set delegating to `core`; the full `MutableSet` API and stdlib collection extensions apply. Constructors: `SetVal()`, `SetVal(size: Int)`, `SetVal(Collection<IValue>)`, `SetVal(vararg IValue)`, `SetVal(Sequence<IValue>)`. Override: `deepCopy(): SetVal`.
- **`MapVal(core: LinkedHashMap<String, IValue> = LinkedHashMap())`** — Delegates `MutableMap<String, IValue>` to the supplied map and keeps its iteration policy. The default map uses insertion order.
- **`MapVal(size: Int)`** — Allocates an empty map for the expected size.
- **`MapVal(value: Map<String, IValue>)`** — Copies entries in iteration order.
- **`MapVal(vararg value: Pair<String, IValue>)`** — Inserts pairs in argument order.
- **`MapVal(values: Sequence<Pair<String, IValue>>)`** — Reads pairs from the sequence.
- **`MapVal(values: List<Pair<String, IValue>>)`** — Reads pairs in list order.
- **`MapVal.deepCopy(): MapVal`** — Recursively copies the mapped values under the `IValue` depth limit.
- **`RangeVal(start: IntVal, endInclusive: IntVal)`** — Stores two inclusive bounds exposed as `first: Long` and `last: Long`.
- **`RangeVal(start: Long, endInclusive: Long)`** — Wraps both bounds in `IntVal`.
- **`RangeVal(start: Number, endInclude: Number)`** — Converts both bounds with `toLong()`.
- **`RangeVal.contains(num: Long): Boolean`** — Tests inclusive membership.
- **`RangeVal.contains(num: Number): Boolean`** — Uses the [numeric membership rules](../design-collection.md#rangeval). Invalid decimal text raises `NumberFormatException`.
- **`RangeVal.contains(num: IntVal): Boolean`** — Tests the integer against both bounds.
- **`RangeVal.contains(range: RangeVal): Boolean`** — Tests both endpoints for membership.
- **`RangeVal.plus(range: RangeVal): RangeVal`** — Takes the lesser start and greater end.
- **`RangeVal.before(range: RangeVal): Boolean`** — Tests whether the receiver ends strictly before the other start.
- **`RangeVal.after(range: RangeVal): Boolean`** — Tests whether the receiver starts strictly after the other end.
- **`<R> RangeVal.map(transform: (IntVal) -> R): List<R>`** — Transforms the two bounds in order.
- **`RangeVal.deepCopy(): RangeVal`** — Returns the immutable receiver.

### Trees and counted histories

- **`StoredTree<out E>`** — Exposes `entry: E` and nullable `left` and `right` children. Construction is internal.
- **`StoredTreeLink<out E>`** — Exposes `weight: Int`, `tree: StoredTree<E>` and `rest: StoredTreeLink<E>?`. Construction is protected.
- **`<E> StoredTreeLink<E>?.prepend(entry: E): StoredTreeLink<E>`** — Shares the previous trees. Weight overflow raises `IllegalStateException`.
- **`<E> StoredTreeLink<E>?.newestFirst(): MutableList<E>`** — Collects entries in preorder in a fresh list.
- **`StoredTrees(propertyKey: String)`** — Identifies a stored property in validation messages.
- **`StoredTrees.malformed(reason: String): String`** — Formats the property name and reason.
- **`StoredTrees.asList(value: IValue, what: String, size: Int? = null): List<IValue>`** — Returns the list contents. A wrong kind or specified size mismatch raises `IllegalStateException`.
- **`StoredTrees.text(value: IValue, what: String): String`** — Reads a string or raises `IllegalStateException` for another kind.
- **`StoredTrees.asInt(value: IValue, what: String): Int`** — Reads an integer in `0..Int.MAX_VALUE` or raises `IllegalStateException`.
- **`<E> StoredTrees.encode(stored: ListVal?, entry: E, encodeEntry: (E) -> IValue): ListVal`** — Prepends an encoded entry. Invalid leading links or weight overflow raise `IllegalStateException`.
- **`<E> StoredTrees.decode(trees: ListVal, capture: (IValue) -> E): StoredTreeLink<E>?`** — Validates the structure and captures entries. Returns `null` for an empty list and raises `IllegalStateException` for malformed structure.
- **`CountedEntry<out K>(key: K, count: Int)`** — Pairs a stable key with its count.
- **`CountedHistory<K>(trees: StoredTreeLink<CountedEntry<K>>?, size: Int)`** — Wraps a root and the caller-supplied entry count.
- **`<K> CountedHistory.prepend(before: CountedHistory<K>?, key: K, count: Int): CountedHistory<K>`** — Adds an entry even for a repeated key. Weight overflow raises `IllegalStateException`.
- **`<K> CountedHistory.from(counted: Map<K, Int>): CountedHistory<K>`** — Builds the history in map iteration order. Weight overflow raises `IllegalStateException`.
- **`CountedHistory<K>.counted(): Map<K, Int>`** — Returns the latest count per key in first insertion order.
- **`CountedHistory<K>.equals(other: Any?): Boolean`** — Compares recorded sizes and newest-first entries.
- **`CountedHistory<K>.hashCode(): Int`** — Hashes the newest-first list.

### Bounded joins

- **`BoundedJoinElement<out M, out T, out S : Any>`** — Represents one of the following three inputs.
- **`BoundedJoinElement.Members<out M>(members: Set<M>)`** — Holds exact members.
- **`BoundedJoinElement.PastK<out M, out T, out S : Any>(kept: Set<M>, types: Set<T>, summary: S?)`** — Holds retained members, normalized types and an optional summary.
- **`BoundedJoinElement.Unknown<out T>(types: Set<T>)`** — Represents an unknown input with the given types.
- **`BoundedJoinPolicy<M, T, S : Any>(keeps: (M) -> Boolean, typesOf: (M) -> Set<T>, plainSummary: S, generalize: (M) -> M = { it }, summaryOf: (M) -> S? = { null }, combineSummary: (S, S) -> S = { _, _ -> plainSummary }, normalizeTypes: (Set<T>) -> Set<T> = { it })`** — Supplies member, type and summary operations.
- **`BoundedJoin<M, T, S : Any>(k: Int, policy: BoundedJoinPolicy<M, T, S>)`** — Sets the exact member bound. A bound below one raises `IllegalArgumentException`.
- **`BoundedJoin<M, T, S>.join(values: Iterable<BoundedJoinElement<M, T, S>>, forcePastK: Boolean = false): BoundedJoinElement<M, T, S>`** — Combines inputs under the policy. Forcing `PastK` bypasses the exact result even for empty input.

### Comparison and enumeration

- **`StoredValueOrder : Comparator<IValue?>`** — Orders absence, integers, text and lists by kind and then content.
- **`StoredValueOrder.compare(left: IValue?, right: IValue?): Int`** — Returns zero for identical references. An inspected unsupported kind raises `IllegalStateException`.
- **`<T> forEachCombination(groups: List<List<T>>, action: (List<T>) -> Unit): Unit`** — Visits one tuple at a time with the rightmost index advancing fastest.
- **`OrderedComparison`** — Exposes `order: Int?`, `canReturn: Boolean` and `mayRaise: Boolean`.
- **`<K, R : OrderedComparison> firstDifference(keys: Iterable<K>, result: (order: Int?, canReturn: Boolean, mayRaise: Boolean) -> R, compare: (K) -> R): R`** — Combines comparisons in order until a known difference, a nonreturning result or exhaustion.

## Configuration

- No configuration is required.

## Gotchas

- `MapVal` keys are `String`, not `IValue`. Use `StrVal.core` to extract the key.
- For `ListVal`, `SetVal` and `MapVal`, `+=` and `-=` mutate the receiver in place. The standard library operators `+` and `-` return `List<IValue>`, `Set<IValue>` and `Map<String, IValue>`, respectively. See [`RangeVal.plus`](../design-collection.md#rangeval) for interval addition.
- Collection equality follows the JDK collection contract: a `ListVal`/`SetVal`/`MapVal` equals any `List`/`Set`/`Map` with equal content. `ListVal(IntVal(1L)) == listOf(IntVal(1L))` is `true`.
- `StrVal.equals(IPrimitiveVal, ignoreCase)` returns `false` for `NullVal`; it never matches the string `"null"`.
- Use `deepCopy()` when a `ListVal`, `SetVal` or `MapVal` must be independent of [mutable content shared through a constructor](../design-collection.md#mutable-collection-contract-listval-setval-mapval).
- A read-only Kotlin collection interface does not freeze caller aliases. Capture fixed content in the consuming graph/schema adapter; return independent mutable copies from compatibility reads. Keep structural record types outside the sealed `IValue` hierarchy.
- `BoolVal` uses singleton instances. `BoolVal(true) === BoolVal.T` is always `true`.
- `NullVal` is a `data object`. Identity comparison (`===`) and equality (`==`) both work.
- `Unsure.new(String)` returns `null` when the string does not match a known `Unsure.core` value.
- Use `IntVal` for signed 64-bit integers and `FloatVal` for binary64 numbers.
- `compareTo` is inconsistent with `equals`: `IntVal(1L)` and `FloatVal(1.0)` compare as equivalent but are not equal. `TreeSet` and `TreeMap` collapse comparator-equivalent keys; `sorted()` and hash collections keep both.
