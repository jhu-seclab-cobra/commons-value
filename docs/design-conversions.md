# commons-value Design -- Extension Functions

Part of [commons-value design](design-primitive.md). Specifies extension functions and exception types.

---

## Design Overview

Public extension functions in edu.jhu.cobra.commons.value convert native inputs to Value instances and project Value instances to JVM objects. They own no language-specific coercion policy.

## Function Specifications

### NumericConversions (extension properties)

Code: `NumericConversions.kt`

**`Long.intVal: IntVal`** -- Wraps Long as IntVal.

**`Int.intVal: IntVal`** -- Widens Int to Long, wraps as IntVal.

**`Short.intVal: IntVal`** -- Widens Short to Long, wraps as IntVal.

**`Byte.intVal: IntVal`** -- Widens Byte to Long, wraps as IntVal.

**`Double.floatVal: FloatVal`** -- Wraps Double as FloatVal.

**`Float.floatVal: FloatVal`** -- Widens Float to Double, wraps as FloatVal.

**`String.intVal: IntVal`** -- Parses string as a 64-bit integer, returns IntVal. Throws `NumberFormatException` on invalid input.

**`String.floatVal: FloatVal`** -- Parses string as a 64-bit floating-point number, returns FloatVal. Throws `NumberFormatException` on invalid input.

### Decimal prefix (extension function)

Code: `DecimalPrefix.kt`

**`String.decimalPrefix(): String?`** -- The longest signed decimal prefix of the text as given, or null when it has none ([spec-decimal-prefix.md](spec-decimal-prefix.md)).

### Checked power (top-level function)

Code: `CheckedPower.kt`

**`checkedPower(base, exponent, finishExact, finishOverflow)`** -- Integer power of signed 64-bit words; the first overflow hands the pending product to `finishOverflow` ([spec-checked-power.md](spec-checked-power.md)).

### NumericRangeChecks (extension properties)

Code: `NumericRangeChecks.kt`

**`Number.isInLongRange / isInIntRange / isInShortRange / isInByteRange: Boolean`** — Integer types that fit entirely in the target range pass directly. Nonfinite floating inputs return `false`. For all other inputs, compare `BigDecimal(toString())` with the inclusive bounds. Invalid decimal text raises `NumberFormatException`.

### PatternConversions (extension functions)

Code: `PatternConversions.kt`

**`StrVal.toRegex(doCaseIgnore: Boolean = false): Regex`** -- Escapes special regex chars, replaces Unsure placeholders with regex patterns (ANY/STR -> `.*`, NUM -> `-?\d+(\.\d+)?([eE][+-]?\d+)?`, BOOL -> `(true|false)`).

**`Unsure.toRegex(doCaseIgnore: Boolean = false): Regex`** -- Returns regex pattern corresponding to Unsure type.

### PrimitiveConversions (extension functions)

Code: `PrimitiveConversions.kt`

**`String.strVal: StrVal`** -- Wraps String as StrVal.

**`ByteArray.strVal: StrVal`** -- The string value of the byte sequence: each well-formed UTF-8 sequence decodes to its character, and each other byte `XX` to the unit U+DCXX. `bytes.strVal.toByteArray()` equals `bytes`; `value.toByteArray().strVal` equals `value` for a value without an unpaired surrogate outside U+DC80..U+DCFF ([design-primitive.md](design-primitive.md#strval)).

**`Char.strVal: StrVal`** -- Wraps Char (as String) as StrVal.

**`Path.strVal: StrVal`** -- Wraps Path string representation as StrVal.

**`File.strVal: StrVal`** -- Wraps File path as StrVal.

**`Boolean.boolVal: BoolVal`** -- Returns `BoolVal.T` for true, `BoolVal.F` for false.

**`Any?.primitiveVal: IPrimitiveVal`** -- Converts to the corresponding IPrimitiveVal: null -> NullVal; Long/Int/Short/Byte -> IntVal; Double/Float -> FloatVal; String/Char -> StrVal; Boolean -> BoolVal; IPrimitiveVal -> identity. Throws `IllegalArgumentException` for unsupported types.

Primitive comparison is the `IPrimitiveVal.compareTo` member: [design-primitive.md](design-primitive.md).

**`String.startsWith(other: StrVal): Boolean`** -- Checks if string starts with StrVal's content.

### JsonTreeConversions (extension function)

Code: `JsonTreeConversions.kt`

**`IValue.toJsonTree(): Any?`** -- Projects the value onto a JSON tree of plain JVM objects: `null`, `String`, `Long`, `Double`, `Boolean`, `List<Any?>`, `Map<String, Any?>`. Non-finite Double values remain NaN or infinities in the JVM projection; the caller chooses rejection, replacement or a writer-specific representation before strict JSON encoding. The module carries no JSON dependency. One-way and deterministic: `Unsure` renders as its enum name, `RangeVal` as the two-element list of its bounds, map entries sort by key, set elements sort in the canonical order of their projected trees (kind rank null < Boolean < Number < String < List < Map, then content). Equal values project onto equal trees. Throws `IllegalArgumentException` on nesting deeper than `MAX_NESTING_DEPTH`.

### CollectionConversions (extension properties)

Code: `CollectionConversions.kt`

**`Collection<*>.listVal: ListVal`** — Converts each element with `toVal`; an unsupported nested input raises `IllegalArgumentException`.

**`Collection<*>.setVal: SetVal`** — Converts each element with `toVal` and removes duplicates; an unsupported nested input raises `IllegalArgumentException`.

**`Map<*, *>.mapVal: MapVal`** — Converts keys with `toString()` and values with `toVal`; a later entry replaces an earlier entry with the same stringified key.

**`IntRange.rangeVal: RangeVal`** — Converts IntRange to RangeVal.

**`LongRange.rangeVal: RangeVal`** — Converts LongRange to RangeVal.

**`ListVal?.orEmpty(): ListVal`** — Returns self or empty ListVal if null.

**`SetVal?.orEmpty(): SetVal`** — Returns self or empty SetVal if null.

**`MapVal?.orEmpty(): MapVal`** — Returns self or empty MapVal if null.

### ValueConversions (top-level extension)

Code: `ValueConversions.kt`

**`Any?.toVal: IValue`** -- Universal converter: IValue -> identity (checked first, so Collection Value instances are never re-wrapped), List -> ListVal, Map -> MapVal, IntRange/LongRange -> RangeVal, Set -> SetVal, every other input -> `Any?.primitiveVal`. Throws `IllegalArgumentException` for unsupported types.

Wire-format helper functions (`asHexInt`, buffer readers): [design-serializer.md](design-serializer.md).

---

## Exception / Error Types

| Exception | When Raised |
|-----------|------------|
| `IllegalArgumentException` | `Any?.toVal` / `Any?.primitiveVal` called on unsupported type; serializer encounters unknown IValue subtype, nesting deeper than `MAX_NESTING_DEPTH`, a map key with unpaired surrogates, or a string value holding an unpaired surrogate outside U+DC80..U+DCFF |
| `ValFormatException` (extends `IllegalArgumentException`) | Any malformed material passed to `deserialize`: unknown tag, truncated payload, invalid size/count prefix, unparsable number, excessive nesting, empty material, trailing material ([design-serializer.md](design-serializer.md)) |
| `IndexOutOfBoundsException` | `ListVal.get`/`set`/`subList` with out-of-range index; `StrVal.get` with out-of-range index |
| `NumberFormatException` | `String.intVal` / `String.floatVal` / `String.asHexInt()` on invalid input |
| `BufferUnderflowException` | WireFormat ByteBuffer/CharBuffer read helpers when insufficient data remains (never leaked by `deserialize`) |

## Caller Examples

```kotlin
import edu.jhu.cobra.commons.value.listVal
import edu.jhu.cobra.commons.value.toJsonTree
val value = listOf(1, 2).listVal
val projected = value.toJsonTree()
projected
```
