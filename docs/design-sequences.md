# commons-value Design -- Sequence Operations

Operations over ordered sequences that the caller supplies. The specifications define their steps and costs: [combinations](spec-combinations.md), [ordered comparison](spec-ordered-comparison.md) and [structural order](spec-value-order.md).

## Design Overview

- **Classes**: `StoredValueOrder`, a comparator object.
- **Relationships**: A caller's comparison outcome implements `OrderedComparison`, and `firstDifference` returns that type.
- **Abstract**: `OrderedComparison`, implemented by the caller.
- **Exceptions**: `IllegalStateException` from `StoredValueOrder`.
- **Dependency roles**: Contract of an outcome: `OrderedComparison`. Operations: `forEachCombination`, `firstDifference`, `StoredValueOrder`.

## Class / Type Specifications

### `StoredValueOrder`

Code: `StoredValueOrder.kt`

**Responsibility:** `object StoredValueOrder : Comparator<IValue?>` orders absent values, `IntVal`, `StrVal` and `ListVal` by kind, then content ([compare](spec-value-order.md#compare), [errors](spec-value-order.md#errors)). It holds no state.

## Function Specifications

### `forEachCombination(groups, action)`

Code: `Combinations.kt`

**Signature:** `inline fun <T> forEachCombination(groups: List<List<T>>, action: (List<T>) -> Unit)`

**Responsibility:** Runs `action` once for each combination of one element from every list ([enumeration](spec-combinations.md#enumeration)).

### `firstDifference(keys, result, compare)`

Code: `OrderedComparison.kt`

**Signature:** `inline fun <K, R : OrderedComparison> firstDifference(keys: Iterable<K>, result: (Int?, Boolean, Boolean) -> R, compare: (K) -> R): R`

**Responsibility:** Folds the outcome of `compare` over `keys` ([first difference](spec-ordered-comparison.md#first-difference)). `OrderedComparison` states what one outcome holds: `order`, null when unknown, `canReturn` and `mayRaise`.

## Exception / Error Types

`IllegalStateException`: `StoredValueOrder` reads a value of another kind.

## Caller Examples

```kotlin
data class Outcome(
    override val order: Int?,
    override val canReturn: Boolean,
    override val mayRaise: Boolean,
) : OrderedComparison

val outcome = firstDifference(listOf(1, 2), ::Outcome) { Outcome(it.compareTo(2), canReturn = true, mayRaise = false) }
check(outcome == Outcome(-1, canReturn = true, mayRaise = false))

forEachCombination(listOf(listOf("a", "b"), listOf("1"))) { println(it) }
check(StoredValueOrder.compare(null, IntVal(1L)) < 0)
```
