# Identity bytes

`IdentityBytes.kt` in package `edu.jhu.cobra.commons.value` holds the byte encoding that a digest of identities reads: the text of a string, a primitive value, the length frame of one part and the escape of a record. It names no source language and reads no field of a consumer. A consumer computes the digest itself; the operations give it the bytes to feed.

A **kept surrogate** is an unpaired surrogate outside U+DC80..U+DCFF, the unit a [StrVal](glossary/glossary-values.md) keeps unchanged and a serializer rejects ([design-serializer.md](design-serializer.md)). The units U+DC80..U+DCFF are **byte units**: `Char.isByteOutsideUtf8()` in `StrValBytes.kt` is the one test for them, and every operation here calls it.

## Operations

| Operation | Result |
|-----------|--------|
| `String.encodeGeneralizedUtf8(): ByteArray` | The bytes of the text with each unpaired surrogate, byte units included, as its three-byte generalized UTF-8 form |
| `IPrimitiveVal.identityBytes(): ByteArray` | The bytes that stand for one primitive value, under the frame of its kind |
| `MessageDigest.updateFramed(part: ByteArray)` | Feeds the length of the part as 4 bytes, big endian, then the part |
| `String.hasSurrogatePairAt(index: Int): Boolean` | Whether the unit at `index` is a high surrogate followed by a low surrogate |
| `String.escapeKeptSurrogates(): String` | The text with each kept surrogate and each literal U+E000 rewritten |
| `IValue.holdsKeptSurrogate(): Boolean` | Whether a string of the value, or a map key of it, holds a kept surrogate |
| `IValue.escapeKeptSurrogates(): IValue` | A copy of the value with each string and each map key escaped |

## Generalized UTF-8 of a text

**Problem** — Given a text, produce bytes such that two different texts never give the same bytes, and a text without an unpaired surrogate gives its UTF-8.

**Steps**

1. If the text holds no surrogate unit, return its UTF-8.
2. Walk the text from index 0. A high surrogate followed by a low surrogate is one pair and the walk skips both units; every other unit is read once.
3. At each unpaired surrogate `u`, write the UTF-8 of the characters since the previous unpaired surrogate, then the three bytes `E0 | (u >> 12)`, `80 | ((u >> 6) & 3F)` and `80 | (u & 3F)`. U+DCFF gives `ED B3 BF`.
4. After the walk write the UTF-8 of the remaining characters.

**Invariants** — A well-formed run of characters has one UTF-8 form, and the three-byte form of a surrogate (lead byte `ED`, second byte `A0..BF`) is never a prefix of the UTF-8 of a character, because a well-formed UTF-8 sequence has second byte `80..9F` after `ED`. So the bytes decode back to the text and the encoding is injective.

**Complexity** — O(n) time and space for a text of n units; each unit is read once and each run is encoded once.

## Identity bytes of a primitive value

| Value | Bytes |
|-------|-------|
| A `StrVal` with no kept surrogate | `StrVal{`, then `StrVal.toByteArray()`, then `}` |
| A `StrVal` with a kept surrogate | `StrVal(`, then the generalized UTF-8 of its `core`, then `)` |
| Any other primitive value | The generalized UTF-8 of its `toString()` text |

**Why two frames** — A string with a kept surrogate shares `toByteArray()` with the string of those bytes (`StrVal("\uD83D")` and `StrVal("\uDCED\uDCA0\uDCBD")` both give `ED A0 BD`). The first frame is `StrVal(`; the frame of the second is `StrVal{`, and no other value part starts with either. Two different strings never give the same bytes.

**Complexity** — O(n) in the units of the string.

## Length frame

`MessageDigest.updateFramed(part)` calls `update` with the 4 bytes of `part.size`, big endian, then with `part`. Parts fed this way give an encoding no other list of parts shares: the lengths fix where each part ends, so `("ab", "c")` and `("a", "bc")` differ. The empty list of parts feeds nothing and a list of one empty part feeds four zero bytes, so those differ too. A part is limited to the size of a byte array.

## Escape of records

**Problem** — A serializer rejects a string value with a kept surrogate. Given a value, produce a value that holds none and from which the original string can be told apart.

**Steps** for `String.escapeKeptSurrogates()`

1. Walk the text with the walk of the generalized UTF-8; copy a surrogate pair and a byte unit unchanged.
2. Write a literal U+E000 as U+E000 U+E000.
3. Write a kept surrogate as U+E000 and its four lowercase hexadecimal digits, left padded with `0` (U+D83D gives `U+E000 d83d`).

`IValue.escapeKeptSurrogates()` applies Step 1 to Step 3 to each `StrVal` and each map key, and copies lists, sets and maps; a value of another kind is returned as it is. `IValue.holdsKeptSurrogate()` visits the same strings and keys.

**Invariants** — After U+E000 comes either U+E000 or four digits, so the escape is read back and is injective. The result holds no kept surrogate, so the serializer accepts it. A map key holding a unit U+DC80..U+DCFF stays in the result, and the serializer still rejects it.

**Complexity** — Each unit of each string and key is read once; the copy of a container allocates once per element, so the work is linear in the size of the value. The recursion depth is the nesting depth of the value.

## Cases

| Input | Result |
|-------|--------|
| `"aé😀".encodeGeneralizedUtf8()` | The UTF-8 of the text |
| `"a\uD83Db".encodeGeneralizedUtf8()` | `61 ED A0 BD 62` |
| `"\uDCFF".encodeGeneralizedUtf8()` | `ED B3 BF` |
| `"💀\uDC80".encodeGeneralizedUtf8()` | `F0 9F 92 80 ED B2 80` |
| `StrVal("\uD83D").identityBytes()` | `StrVal(` `ED A0 BD` `)` |
| `StrVal("\uDCFF").identityBytes()` | `StrVal{` `FF` `}` |
| `"d83d".escapeKeptSurrogates()` | `U+E000 U+E000 d83d` |
| `"💀\uDCFF".escapeKeptSurrogates()` | The same text |
