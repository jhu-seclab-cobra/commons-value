# Conversion Extensions

> Kotlin extension properties and functions for native-to-Value conversion and regex.

## Quick Start

```kotlin
import edu.jhu.cobra.commons.value.intVal
import edu.jhu.cobra.commons.value.listVal
val number = 42.intVal
val collection = listOf(1, 2).listVal
collection.first()
```

## API

### Primitive Conversion Extensions

- **`Int.intVal: IntVal`** -- Converts `Int` to `IntVal` (widens to `Long`).
- **`Long.intVal: IntVal`** -- Wraps `Long` in `IntVal`.
- **`Short.intVal: IntVal`** -- Converts `Short` to `IntVal` (widens to `Long`).
- **`Byte.intVal: IntVal`** -- Converts `Byte` to `IntVal` (widens to `Long`).
- **`String.intVal: IntVal`** -- Parses string to `IntVal`. Raises `NumberFormatException` on invalid input.
- **`Double.floatVal: FloatVal`** -- Wraps `Double` in `FloatVal`.
- **`Float.floatVal: FloatVal`** -- Converts `Float` to `FloatVal` (widens to `Double`).
- **`String.floatVal: FloatVal`** -- Parses string to `FloatVal`. Raises `NumberFormatException` on invalid input.
- **`String.strVal: StrVal`** -- Wraps string in `StrVal`.
- **`ByteArray.strVal: StrVal`** -- The `StrVal` of a byte sequence: well-formed UTF-8 decodes to characters, each other byte `XX` to the unit U+DCXX; `bytes.strVal.toByteArray()` equals `bytes`.
- **`Char.strVal: StrVal`** -- Wraps character as single-char `StrVal`.
- **`Path.strVal: StrVal`** -- Wraps `java.nio.file.Path` as `StrVal`.
- **`File.strVal: StrVal`** -- Wraps `java.io.File` path as `StrVal`.
- **`Boolean.boolVal: BoolVal`** -- Returns `BoolVal.T` or `BoolVal.F`.
- **`Any?.primitiveVal: IPrimitiveVal`** -- Converts `null`, `Long`/`Int`/`Short`/`Byte`, `Double`/`Float`, `String`, `Char`, `Boolean`, or existing `IPrimitiveVal`. Raises `IllegalArgumentException` on unsupported types.
- **`Any?.toVal: IValue`** -- Converts any supported type including collections (`List`, `Set`, `Map`, `IntRange`, `LongRange`) and existing `IValue`. Raises `IllegalArgumentException` on unsupported types.

### Collection Conversion Extensions

- **`Collection<*>.listVal: ListVal`** -- Converts collection elements via `toVal`.
- **`Collection<*>.setVal: SetVal`** -- Converts collection elements via `toVal`, deduplicating.
- **`Map<*, *>.mapVal: MapVal`** -- Converts keys via `toString()`, values via `toVal`.
- **`IntRange.rangeVal: RangeVal`** -- Converts `IntRange` to `RangeVal`.
- **`LongRange.rangeVal: RangeVal`** -- Converts `LongRange` to `RangeVal`.

### JSON Tree Projection

- **`IValue.toJsonTree(): Any?`** -- Projects the value onto plain JVM objects (`null`, `String`, `Long`, `Double`, `Boolean`, `List`, `Map<String, _>`) for a JSON writer selected by the caller; NaN and infinities remain non-finite JVM Double values and require a caller-selected policy for strict JSON. One-way: `Unsure` -> enum name, `RangeVal` -> `[start, end]`, map keys sorted, set elements in canonical order. Raises `IllegalArgumentException` on nesting deeper than 1000.

### Null-Safe Defaults

- **`ListVal?.orEmpty(): ListVal`** -- Returns receiver or empty `ListVal`.
- **`MapVal?.orEmpty(): MapVal`** -- Returns receiver or empty `MapVal`.
- **`SetVal?.orEmpty(): SetVal`** -- Returns receiver or empty `SetVal`.

### Regex

- **`StrVal.toRegex(doCaseIgnore: Boolean = false): Regex`** — Escapes literal text and substitutes both `Unsure.core` and `Unsure.toString()` placeholders. `ANY` and `STR` use `.*`, `BOOL` uses `(true|false)` and `NUM` uses `-?\d+(\.\d+)?([eE][+-]?\d+)?`.
- **`Unsure.toRegex(doCaseIgnore: Boolean = false): Regex`** -- Returns the regex pattern for the `Unsure` variant.

### Range Checks (on `Number`)

- **`Number.isInLongRange: Boolean`** -- `true` if the exact numeric value fits in `Long` (BigDecimal comparison; `false` for NaN and infinities; fractional values judged by numeric value).
- **`Number.isInIntRange: Boolean`** -- `true` if the exact numeric value fits in `Int` (same semantics as `isInLongRange`).
- **`Number.isInShortRange: Boolean`** -- `true` if the exact numeric value fits in `Short` (same semantics as `isInLongRange`).
- **`Number.isInByteRange: Boolean`** -- `true` if the exact numeric value fits in `Byte` (same semantics as `isInLongRange`).

### String Interop

- **`String.startsWith(other: StrVal): Boolean`** -- Checks prefix against `StrVal.core`.

### Numeric and Boolean operations

- **`String.decimalPrefix(): String?`** — Returns the longest signed decimal prefix or `null` if none exists.
- **`Double.truncatedIntVal(): IntVal?`** — Truncates toward zero in the [supported range](../design-float-truncation.md#function) and returns `null` outside it.
- **`<R> checkedPower(base: Long, exponent: Long, finishExact: (power: Long) -> R, finishOverflow: (scale: Double, factor: Double, remaining: Long) -> R): R`** — Returns the exact completion or the result of the overflow continuation at the first overflowing product.
- **`<T : IPrimitiveVal> computeConverted(left: IPrimitiveVal, right: IPrimitiveVal, convert: (IPrimitiveVal) -> T?, op: (T, T) -> IPrimitiveVal?): IPrimitiveVal?`** — Converts both operands in order and calls `op` only if both conversions succeed. Otherwise returns `null`.
- **`IPrimitiveVal.isZero(): Boolean`** — Recognizes integer zero and both floating-point zeros.
- **`BoolVal.not(): BoolVal`** — Negates the receiver.
- **`BoolVal.and(other: BoolVal): BoolVal`** — Returns true when both operands are true.
- **`BoolVal.or(other: BoolVal): BoolVal`** — Returns true when either operand is true.
- **`BoolVal.xor(other: BoolVal): BoolVal`** — Returns true when the operands differ.

### Bytes and text runs

- **`String.asciiFold(): String`** — Lowercases only ASCII uppercase letters.
- **`String.byteString(): String`** — Represents each byte of the canonical text by one character with the same unsigned code.
- **`StrVal.bytewiseNot(): StrVal`** — Inverts every bit of each byte.
- **`StrVal.zipBytes(other: StrVal, shorter: Boolean, combine: (Int, Int) -> Int): StrVal`** — Combines unsigned byte pairs and keeps the low eight bits. With `shorter = false`, copies the longer tail unchanged.
- **`<T> mergeLiteralRuns(parts: List<T>, literalText: (T) -> String?, makeLiteral: (String) -> T): List<T>`** — Canonicalizes adjacent literal text together and supplies one empty literal if nothing remains.
- **`<T> String.matchesLiteralParts(parts: List<T>, literalText: (T) -> String?): Boolean`** — Matches literals by byte with gaps for nonliteral parts. Adjacent literals raise `IllegalArgumentException`.
- **`<S, P> splitTextRuns(items: List<S>, textOf: (S) -> String?, textItem: (String) -> S, separator: Regex, assemble: (List<S>) -> P): List<P>`** — Splits text items at matches, preserves opaque items and assembles each part in order.

### Identity bytes and escaping

- **`String.encodeGeneralizedUtf8(): ByteArray`** — Encodes each unpaired surrogate in three bytes and all other text as UTF-8.
- **`IPrimitiveVal.identityBytes(): ByteArray`** — Returns the [identity representation](../spec-identity-bytes.md) for this primitive.
- **`MessageDigest.updateFramed(part: ByteArray): Unit`** — Supplies the four-byte big-endian length followed by the bytes.
- **`String.hasSurrogatePairAt(index: Int): Boolean`** — Checks for a pair starting at the given index. An invalid index raises `IndexOutOfBoundsException`.
- **`IValue.holdsKeptSurrogate(): Boolean`** — Searches strings and map keys recursively for a [kept surrogate](../glossary/glossary-values.md#kept-surrogate).
- **`String.escapeKeptSurrogates(): String`** — Doubles U+E000 and escapes each kept surrogate with U+E000 and four hexadecimal digits.
- **`IValue.escapeKeptSurrogates(): IValue`** — Applies string escaping recursively to strings and map keys.

## Configuration

- No configuration is required.

## Gotchas

- `Any?.toVal` delegates to type-specific extensions. Unsupported types raise `IllegalArgumentException`.
- `Map<*, *>.mapVal` calls `toString()` on keys -- non-string keys lose type information.
- Primitive comparison is the `Comparable` member on `IPrimitiveVal` (see [core.md](core.md)), not an extension.
