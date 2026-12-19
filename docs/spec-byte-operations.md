# commons-value — Byte and ASCII operations

`ByteOperations.kt` in `edu.jhu.cobra.commons.value` provides ASCII letter folding, a one-character-per-byte view of canonical text, byte-wise inversion and pairwise byte mapping on [StrVal](glossary/glossary-values.md). None of these operations carries a source-language rule: the caller chooses which operator truncates to the shorter byte sequence and which keeps the longer tail. Their signatures belong in [design-conversions.md](design-conversions.md).

## ASCII folding (`String.asciiFold`)

**Problem** — Fold every character in `'A'..'Z'` to its lowercase letter `'a'..'z'` while leaving every other UTF-16 unit unchanged.

**Steps**

1. Scan the text; if no unit lies in `'A'..'Z'`, return the receiver unchanged.
2. Otherwise build a string of the same length, replacing each unit in `'A'..'Z'` by its lowercase character and copying every other unit as is.

**Invariants** — No unit at or above U+0080 changes, including non-ASCII letters (`Å`, `É`) and unpaired units U+DC80..U+DCFF that stand for bytes outside UTF-8. Folding per UTF-16 unit agrees with folding per byte because no non-ASCII UTF-8 byte falls in `0x41..0x5A`.

**Complexity** — O(n) time for a text of n UTF-16 units; O(1) extra space when no uppercase ASCII letter occurs, O(n) otherwise.

## Byte view (`String.byteString`)

**Problem** — Produce one character U+0000..U+00FF for each byte of the canonical text, as encoded by `StrVal(this).toByteArray()`.

**Steps**

1. Scan the text; if every unit is below U+0080, return the receiver unchanged.
2. Otherwise encode `StrVal(this).toByteArray()` and decode those bytes with ISO-8859-1.

**Invariants** — Equivalent spellings of the same bytes give the same string (`"é".byteString()` and `"\uDCC3\uDCA9".byteString()` are both `"Ã©"`). ASCII text returns the same reference without allocating a byte array.

**Complexity** — O(n) time for a text of n units; O(1) extra space for ASCII text, O(n) otherwise.

## Byte-wise inversion (`StrVal.bytewiseNot`)

**Problem** — Invert all eight bits of every byte of a `StrVal` and return the `StrVal` of the inverted bytes.

**Steps**

1. Extract `source = toByteArray()`.
2. Allocate a `ByteArray` of length `source.size` with entry `i` set to `source[i].toInt().inv().toByte()`, and return its `strVal`.

**Invariants** — Every byte outside UTF-8 participates as that byte, and output bytes outside UTF-8 remain exact units U+DC80..U+DCFF.

**Complexity** — O(n) time and O(n) space in the byte length n.

## Pairwise byte mapping (`StrVal.zipBytes`)

**Problem** — Combine the bytes of two `StrVal` operands pairwise with a caller-supplied function `combine: (Int, Int) -> Int` and an explicit length choice `shorter: Boolean`.

**Steps**

1. Extract `left = toByteArray()` and `right = other.toByteArray()`.
2. Let `size` be `min(left.size, right.size)` when `shorter` is `true`, and `max(left.size, right.size)` when `shorter` is `false`.
3. For each index `i` in `0 until size`:
   - If `i >= left.size`, output `right[i]`.
   - Else if `i >= right.size`, output `left[i]`.
   - Else output `combine(left[i].toInt() and 0xFF, right[i].toInt() and 0xFF).toByte()`.
4. Return the `ByteArray` wrapped via `ByteArray.strVal`.

**Invariants** — Each common index passes unsigned byte values `0..255` to `combine` and keeps the low eight bits of its result. When `shorter` is `false`, trailing bytes beyond the shorter operand are copied without calling `combine`.

**Complexity** — O(n + m) time and O(max(n, m)) space for operands of n and m bytes; the inline declaration avoids boxing or lambda allocation inside the byte loop.

## Cases

| Operation | Input | Output |
|-----------|-------|--------|
| `asciiFold()` | `"AbC_Å\uDCC3"` | `"abc_Å\uDCC3"` |
| `byteString()` | `"\uDCC3\uDCA9_run"` | `"Ã©_run"` |
| `bytewiseNot()` | `"a".strVal` | `"\uDC9E".strVal` |
| `zipBytes(shorter = true)` | `"abc".strVal`, `"ab".strVal`, `and` | `"ab".strVal` |
| `zipBytes(shorter = false)` | `"ab".strVal`, `"abc".strVal`, `or` | `"abc".strVal` |
