# commons-value Design -- Split Text Runs

Callers of `splitTextRuns` supply the text projection, item constructor, separator and part builder.

## Function

Code: `SplitRuns.kt`

```kotlin
public inline fun <S, P> splitTextRuns(
    items: List<S>,
    textOf: (S) -> String?,
    textItem: (String) -> S,
    separator: Regex,
    assemble: (List<S>) -> P,
): List<P>
```

See [split behavior and cost](spec-split-runs.md#scan-and-split) and [cases](spec-split-runs.md#cases).

## Caller Examples

```kotlin
val items = listOf("a/b")
val parts = splitTextRuns(items, { it }, { it }, Regex("/")) { it.single() }
check(parts == listOf("a", "b"))
```
