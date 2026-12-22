# commons-value — Serialization

## Problem

Input: a supported acyclic [Value](glossary/glossary-values.md#value) graph for encoding, or one complete serialized material for decoding.
Output: material preserving Value form and content, or the reconstructed Value under [model invariants](model.md#invariants).
Material errors raise ValFormatException; unsupported nesting, a map key holding an unpaired surrogate, or a string value holding an unpaired surrogate outside U+DC80..U+DCFF at encoding raise IllegalArgumentException.

## Steps

1. Start at depth zero and reject a Value occurrence deeper than 1000.
2. For encoding, select the material-specific Type Tag and encode a primitive payload or range bounds according to [the format design](design-serializer.md).
3. Validate map keys as well-formed UTF-16, and reject a string value holding an unpaired surrogate outside U+DC80..U+DCFF. A string value holding an unpaired unit U+DC80..U+DCFF encodes its bytes under the string-bytes tag; any other string value encodes under the string tag, as its bytes, which are UTF-8, in byte formats.
4. Encode container children at depth plus one in iteration order and place their counts or length-prefixed windows in the material-specific container layout.
5. For decoding, read the Type Tag and reject unknown tags or truncated payloads.
6. Validate each size or count before using it. Check each child against its expected Value form as it is decoded. Binary keys and ordinary binary string payloads require valid UTF-8. A byte string must contain at least one byte outside a well-formed UTF-8 sequence.
7. Decode each child within its window or count boundary, advancing depth and verifying required delimiters.
8. Require the complete top-level material and every length-prefixed child window to be consumed exactly.
9. Map decoding failures to ValFormatException with their cause.

## Invariants

- Each material is interpreted by the serializer that owns its format; coinciding primitive encodings imply no general interchangeability.
- Each child belongs to exactly one encoded occurrence, even when the source graph shares object identities.
- An invalid size cannot address material outside the current window.
- The byte-array format uses a BOOL tag with payload; buffer formats use the tag-only boolean variants.

## Termination

Encoding visits finitely many expanded occurrences on supported inputs and must reject excessive depth. See [buffer stack limits](design-serializer.md#open-gaps).
Decoding consumes bounded material and counts, or rejects malformed input; recursive decoding increases depth.

## Complexity

Let b be the material length in bytes or UTF-16 code units, n the number of Value occurrences after expanding shared references, and d the maximum depth, with the root at depth zero.
Nested material construction has a conservative O((d + 1) × (b + n)) time and storage bound because intermediate child material may be copied by ancestors.
Decoding takes at most O((d + 1) × (b + n)) work for traversal and copying. Container hashing and storage for the result are additional costs. Numeric parsing depends on the length of the numeric text.
Each occurrence contributes work at its own level and may contribute at each of its ancestors, for at most d + 1 levels.
