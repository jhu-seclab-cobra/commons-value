# commons-value — Split text runs

Split each text item at regular expression matches and keep opaque items whole in the current part. See [the function signature](design-split-runs.md#function).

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

**Complexity** — For n items, p pieces and b units of produced text, allow O(n + p) time plus split and callback costs and O(n + p + b) storage plus callback results and regex workspace.

## Cases

| Items | Separator | Output parts |
|-------|-----------|--------------|
| `[]` | `/` | `[[]]` |
| `[null, "abc", null]` | `/` | `[[null, "abc", null]]` |
| `["/a/"]` | `[\\/]+` | `[[""], ["a"], [""]]` |
| `["a//b"]` | `[\\/]+` | `[["a"], ["b"]]` |
| `["a\\\\b"]` | `\\` | `[["a"], [""], ["b"]]` |
| `["x", null, "a/b", null, "y"]` | `/` | `[["x", null, "a"], ["b", null, "y"]]` |
