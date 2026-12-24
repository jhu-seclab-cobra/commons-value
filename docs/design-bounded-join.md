# commons-value Design -- Bounded Join

The [bounded join specification](spec-bounded-join.md) defines the elements, the steps of the join, its invariants and its cost.

## Design Overview

- **Classes**: `BoundedJoin`, `BoundedJoinPolicy`, `Members`, `PastK`, `Unknown`.
- **Relationships**: `BoundedJoin` holds one `BoundedJoinPolicy` and reads and returns `BoundedJoinElement` values.
- **Abstract**: the sealed interface `BoundedJoinElement`, implemented by `Members`, `PastK` and `Unknown`. It is outside the closed [IValue](design-primitive.md#ivalue) hierarchy.
- **Exceptions**: `IllegalArgumentException` from the `BoundedJoin` constructor.
- **Dependency roles**: Data holders: the three element classes. Rules of the caller: `BoundedJoinPolicy`. Operation: `BoundedJoin`.

## Class / Type Specifications

### `BoundedJoin<M, T, S : Any>`

Code: `BoundedJoin.kt`

**Responsibility:** Joins a sequence of elements under the bound `k` and one policy.

**State:** `k` and the policy, both fixed at construction. A call keeps nothing for the next one.

**Methods:** `join(values: Iterable<BoundedJoinElement<M, T, S>>, forcePastK: Boolean = false): BoundedJoinElement<M, T, S>` returns a `Members` or a `PastK` element ([join](spec-bounded-join.md#join)). [Grouping of joins](design-collection.md#open-gaps) records a normalization under which the result depends on the grouping.

### `BoundedJoinElement<out M, out T, out S : Any>`

Code: `BoundedJoinElement.kt`

**Responsibility:** The values the join reads and returns ([elements](spec-bounded-join.md#elements-and-policy)). `Unknown` occurs as an input only.

### `BoundedJoinPolicy<M, T, S : Any>`

Code: `BoundedJoinPolicy.kt`

**Responsibility:** Holds the caller's rules for retention, type sets, generalization and summary combination as function values ([policy](spec-bounded-join.md#elements-and-policy)). It computes nothing itself.

## Exception / Error Types

`IllegalArgumentException`: the bound `k` is below 1.

## Caller Examples

```kotlin
val policy = BoundedJoinPolicy<Int, String, String>(
    keeps = { it < 10 },
    typesOf = { setOf("int") },
    plainSummary = "any",
)
val inputs = listOf(1, 20).map { BoundedJoinElement.Members(setOf(it)) }
val joined = BoundedJoin(k = 1, policy = policy).join(inputs)
check(joined == BoundedJoinElement.PastK(setOf(1), setOf("int"), "any"))
```
