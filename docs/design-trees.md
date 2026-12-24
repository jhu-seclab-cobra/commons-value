# Persistent list of trees

## Design Overview

The public types in `edu.jhu.cobra.commons.value` of commons-value implement the [Persistent list of trees](glossary/glossary-values.md#persistent-list-of-trees) outside the sealed `IValue` hierarchy. [Prepend and traversal](spec-trees.md) operate on typed roots and nested `ListVal` records. The caller supplies entry conversion and keeps shared content stable under the [mutable collection contract](design-collection.md#mutable-collection-contract-listval-setval-mapval).

## Class / Type Specifications

Code: `StoredTrees.kt`

- `StoredTree<E>` holds a captured `entry` and its nullable `left` and `right` children. Only the module constructs trees.
- `StoredTreeLink<E>` holds the first tree's `weight`, the `tree` and the remaining links in `rest`. A null root denotes an empty sequence. Callers can inspect sharing by identity. Its protected constructor and open properties allow observers to count reads while preserving the original weight, tree and suffix contents.
- `StoredTrees(propertyKey: String)` uses the caller's key in diagnostics. The encoded empty list is `[]`. A link is `[weight, tree, rest]` with an `IntVal` weight. A tree is `[entry]` or `[entry, left, right]`. The two three-field lengths are private constants fixed by this layout.
- Internal `TreeFormat` reads a `TreeHead` and constructs leaves, branches and links. `StoredTreeFormat` implements it for typed entries. The encoded implementation delays entry conversion until the head checks succeed.

## Function Specifications

| Operation | Input and result |
|-----------|------------------|
| `StoredTreeLink<E>?.prepend(entry: E)` | Returns a nonempty typed root sharing the old sequence and retaining the supplied entry by reference. |
| `StoredTreeLink<E>?.newestFirst()` | Returns a fresh mutable list of entry references in preorder. Callers may reverse the result independently. |
| `StoredTrees.encode(stored: ListVal?, entry: E, encodeEntry: (E) -> IValue)` | Prepends one encoded entry, treating `null` as an empty sequence. Checks only the first two link shapes and weights when present. Returns a nonempty list sharing older trees. |
| `StoredTrees.decode(trees: ListVal, capture: (IValue) -> E)` | Checks the full list and returns a typed root or null for an empty list. Capture checks each entry and supplies its retained content. |
| `asList(value: IValue, what: String, size: Int? = null)` | Returns a view of the list named by `what`, checking its exact length when supplied. |
| `text(value: IValue, what: String)` | Reads the named `StrVal` as a string. |
| `asInt(value: IValue, what: String)` | Reads the named `IntVal` as an integer in 0 through `Int.MAX_VALUE`. |
| `malformed(reason: String)` | Formats a diagnostic with the key and the caller's reason for rejecting an entry. |

## Exception / Error Types

A wrong kind, length, weight or order raises `IllegalStateException` naming the key. A joined weight exceeding `Int.MAX_VALUE` raises `IllegalStateException` before construction. Entry callback exceptions propagate unchanged.

## Caller Examples

```kotlin
import edu.jhu.cobra.commons.value.StoredTrees
import edu.jhu.cobra.commons.value.StrVal
import edu.jhu.cobra.commons.value.newestFirst
import edu.jhu.cobra.commons.value.prepend

val records = StoredTrees("names")
val encoded = records.encode(null, "one") { StrVal(it) }
val root = records.decode(encoded) { records.text(it, "name") }
val next = root.prepend("two")
check(next.newestFirst() == listOf("two", "one"))
```
