# commons-value — Decimal prefix

`String.decimalPrefix()` in `DecimalPrefix.kt` gives the longest prefix of a text that is a signed decimal number. It owns no source-language rule: a caller that trims whitespace, converts the prefix or rejects a text without one does so itself. Its signature is listed in [design-conversions.md](design-conversions.md).

## Scan

**Problem** — Given a text, produce its longest prefix of the form sign, integer digits, decimal point with fraction digits, exponent, in which the sign, the decimal point with its digits and the exponent are each optional and at least one integer or fraction digit is present; produce nothing when no such prefix exists. The text is read as given, so a leading space gives no prefix.

**Steps**

1. Let `i` be 1 when the first character is `+` or `-`, else 0.
2. Count the digits starting at `i` as the integer digits and advance `i` past them.
3. If the character at `i` is `.`, count the digits after it as the fraction digits and advance `i` past the point and those digits.
4. If the integer digit count plus the fraction digit count is 0, produce nothing.
5. If the character at `i` is `e` or `E`, let `j` be `i + 1`, advanced by one when the character at `j` is `+` or `-`. Count the digits starting at `j`. When that count is at least 1, advance `i` past them; otherwise leave `i` unchanged, so the exponent is not part of the prefix.
6. Produce the characters before `i`.

**Invariants**

- `i` never exceeds the length of the text, and no step moves it backward.
- The produced prefix starts at the first character of the text and ends at `i`.
- An exponent is part of the prefix only with at least one exponent digit.
- A point without fraction digits is part of the prefix when integer digits precede it (`"1."` gives `"1."`); a point with no digit on either side gives nothing (`"."`).

**Termination** — Each digit scan advances its local index over ASCII digits and stops at the first other character or the end of the text.

**Complexity** — O(n) time for a text of n characters, one pass with direct character tests and no callback; O(n) space for the produced substring.

## Cases

| Text | Prefix |
|------|--------|
| `"5abc"` | `"5"` |
| `"-12.x"` | `"-12."` |
| `".5"` | `".5"` |
| `"1e"`, `"1e+"` | `"1"` |
| `"1e+5"` | `"1e+5"` |
| `"abc"`, `"."`, `"-e5"`, `""` | none |
