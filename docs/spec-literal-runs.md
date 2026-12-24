# commons-value — Literal runs and anchored byte matching

`LiteralRuns.kt` in `edu.jhu.cobra.commons.value` provides canonical merging of adjacent literal runs and anchored byte-wise matching of literal parts separated by gaps. Neither declaration carries a source-language rule or a consumer's segment type: callers supply a projection from their own part type to literal text or `null` for a non-literal gap. Their signatures are listed in [design-byte-operations.md](design-byte-operations.md#literal-runs).

## Merge literal runs (`mergeLiteralRuns`)

**Problem** — Use `literalText` to identify literals in `parts`. Concatenate each run of adjacent literals in UTF-16 order and canonicalize the combined text before calling `makeLiteral`. Preserve nonliteral parts, discard empty runs and return one empty literal if no part remains.

**Steps**

1. Initialize an empty result list `merged` and an empty character buffer `run`.
2. For each `part` in `parts`:
   1. If `literalText(part)` is non-null, append it to `run`.
   2. Otherwise flush `run`: when `run` is non-empty, append `makeLiteral(StrVal(run.toString()).core)` to `merged` and clear `run`; then append `part` to `merged`.
3. Flush any remaining non-empty `run`.
4. Return `merged` if non-empty, else `listOf(makeLiteral(""))`.

**Invariants** — No two consecutive elements of the result are literals. No empty literal appears when the result has more than one element. Adjacent units standing for raw bytes that form a valid UTF-8 sequence (such as U+DCC3 followed by U+DCA9) canonicalize to that character (`é`).

**Termination** — One forward pass over `parts`.

**Complexity** — O(n) time and O(n) space in the total length of literal text plus the number of parts.

## Anchored byte matching (`String.matchesLiteralParts`)

**Problem** — Given a target text, a list `parts` of literal parts separated by gaps, and a pure projection `literalText: (T) -> String?` (`null` for a gap), decide whether the bytes of the target text (`String.byteString`) match the sequence, where each gap admits any byte sequence including the empty sequence.

**Steps**

1. Verify that no two consecutive elements of `parts` have non-null `literalText`; otherwise raise `IllegalArgumentException`.
2. If `parts` is empty, return `isEmpty()`.
3. If `parts` has one element, return `true` for a gap, or `literal.byteString() == byteString()` for a literal.
4. Otherwise let `lead` be the byte view of the first element if literal (else `""`), `trail` the byte view of the last element if literal (else `""`), `bytes = byteString()`, and `end = bytes.length - trail.length`.
5. If `end < lead.length`, `!bytes.startsWith(lead)`, or `!bytes.endsWith(trail)`, return `false`.
6. Set `cursor = lead.length`. For each element at index `1 until parts.lastIndex`:
   1. Skip gaps (`literalText` is `null`).
   2. Let `text = literal.byteString()` and find the earliest occurrence `match = bytes.indexOf(text, startIndex = cursor)`.
   3. If `match < 0` or `match + text.length > end`, return `false`.
   4. Advance `cursor = match + text.length`.
7. Return `true`.

**Invariants** — Leading and trailing literals anchor the ends without overlapping (`lead.length + trail.length <= bytes.length`). Taking the earliest match for each interior literal leaves the widest remaining suffix for all subsequent interior literals, so greedy matching is exact. A partial UTF-8 sequence can match when the other parts and gaps account for all remaining bytes at the required positions.

**Termination** — One validation pass over `parts` and one monotonic forward pass over interior parts and target bytes.

**Complexity** — For p constant-time indexed parts and b total target and literal bytes, allow O(p + b) traversal and conversion time plus substring search and projection costs. Temporary byte views occupy O(b) space.

## Cases

| Operation | Input | Output |
|-----------|-------|--------|
| `mergeLiteralRuns` | `["a\uDCC3", "\uDCA9", null, "b", "c"]` | `["aé", null, "bc"]` |
| `mergeLiteralRuns` | `["", null, ""]` | `[null]` |
| `mergeLiteralRuns` | `[]` | `[""]` |
| `matchesLiteralParts` | `"é_run"`, `["\uDCC3", null, "run"]` | `true` |
| `matchesLiteralParts` | `"a_abxabbc_z"`, `["a", null, "ab", null, "bc", null, "z"]` | `true` |
| `matchesLiteralParts` | `"a_abc_z"`, `["a", null, "ab", null, "bc", null, "z"]` | `false` |
| `matchesLiteralParts` | `"axb"`, `["a", "b"]` | `IllegalArgumentException` |
