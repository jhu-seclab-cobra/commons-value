# commons-value — Split text runs

`splitTextRuns` in `SplitRuns.kt` (`edu.jhu.cobra.commons.value`) splits a sequence of items into parts by splitting each text item at matches of a regular expression while keeping opaque items whole in the current part. It names no source language or consumer segment type. See [design-split-runs.md](design-split-runs.md); its signature belongs in [design-conversions.md](design-conversions.md).

## Scan and split

**Problem** — Given a list `items`, a projection `textOf: (S) -> String?` (`null` for an opaque item), a constructor `textItem: (String) -> S`, a `separator: Regex`, and a builder `assemble: (List<S>) -> P`, produce the list of assembled parts obtained by splitting each text item with `String.split(separator)` and keeping every opaque item whole in the part active when it is reached.

**Steps**

1. Initialize `parts` with one empty item list `mutableListOf(mutableListOf<S>())`.
2. For each `item` in `items`:
   1. Call `text = textOf(item)` once.
   2. If `text` is `null`, append `item` unchanged to `parts.last()` and continue to the next item.
   3. Split `text` with `pieces = text.split(separator)`.
   4. Append `textItem(pieces.first())` to `parts.last()`.
   5. For each `piece` in `pieces` from index `1` onward, append a new list `mutableListOf(textItem(piece))` to `parts`.
3. Map each part list in `parts` through `assemble` in order and return the resulting new list.

**Invariants**

- At least one part always exists; an empty `items` list yields `[assemble(emptyList())]`.
- `textOf` runs exactly once per element of `items`; `items` is never mutated.
- Every piece produced by `String.split(separator)` — including the first piece and any empty piece — is passed once to `textItem` without merging, trimming, or dropping.
- Opaque items before a split stay in the current part; opaque items after a split enter the part opened by the text item's final piece.
- `assemble` runs only after the entire `items` scan completes, once per part in part order.

**Termination** — One forward pass over `items`, one finite pass over each text item's split pieces, and one pass over `parts`.

**Complexity** — Linear in the number of input items, the total split work across text items, and the total produced pieces. Inline expansion places caller lambdas directly at the call site without extra calls or captures.

## Cases

| Items | Separator | Output parts |
|-------|-----------|--------------|
| `[]` | `/` | `[[]]` |
| `[null, "abc", null]` | `/` | `[[null, "abc", null]]` |
| `["/a/"]` | `[\\/]+` | `[[""], ["a"], [""]]` |
| `["a//b"]` | `[\\/]+` | `[["a"], ["b"]]` |
| `["a\\\\b"]` | `\\` | `[["a"], [""], ["b"]]` |
| `["x", null, "a/b", null, "y"]` | `/` | `[["x", null, "a"], ["b", null, "y"]]` |
