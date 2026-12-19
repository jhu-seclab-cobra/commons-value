# commons-value Design -- Split Text Runs

Part of [commons-value design](design-primitive.md). Specifies `splitTextRuns` in `SplitRuns.kt` (module `commons-value`, `public`). It owns no source-language rule: callers supply the item text projection, item constructor, separator regex, and part builder. See [spec-split-runs.md](spec-split-runs.md) for the algorithm and cases; its signature belongs in [design-conversions.md](design-conversions.md).

## Function

```kotlin
public inline fun <S, P> splitTextRuns(
    items: List<S>,
    textOf: (S) -> String?,
    textItem: (String) -> S,
    separator: Regex,
    assemble: (List<S>) -> P,
): List<P>
```

- One part exists before the first item, so an empty input list produces a single part built from an empty item list.
- Each item is inspected once via `textOf`. When `textOf` returns `null`, the item is opaque and goes unchanged to the end of the current part.
- Otherwise the text is split by `String.split(separator)`. The first piece goes through `textItem` onto the current part, and each later piece opens a new part with `textItem(piece)`.
- No piece is merged, trimmed, or dropped; empty pieces and the first piece pass through `textItem`.
- After scanning all items, `assemble` runs once per part in order and returns a new list without mutating `items`.

## Cost

One linear scan over `items`, one `textOf` call per item, one `String.split(separator)` per text item, one `textItem` call per split piece, and one `assemble` call per output part. Because the function is `inline`, caller lambdas expand in place without extra call frames or captures.

## Cases

| Input items | Separator | Parts |
|-------------|-----------|-------|
| `[]` | `/` | `[[]]` |
| `[null, "abc"]` | `/` | `[[null, "abc"]]` |
| `["/a/"]` | `[\\/]+` | `[[""], ["a"], [""]]` |
| `["a//b"]` | `[\\/]+` | `[["a"], ["b"]]` |
| `["a\\\\b"]` | `\\` | `[["a"], [""], ["b"]]` |
| `[null, "a/b", null]` | `/` | `[[null, "a"], ["b", null]]` |
