# commons-value Design -- Primitive Operations

Part of [commons-value design](design-primitive.md). Specifies binary primitive conversion, numeric zero check and Boolean operations on [Primitive Value](glossary/glossary-values.md#primitive-value) instances in `edu.jhu.cobra.commons.value`. None of these operations carries a source-language rule: the caller supplies any conversion policy and interprets the outcome. Their signatures belong in [design-conversions.md](design-conversions.md) and [design-primitive.md](design-primitive.md).

---

## Binary Conversion (`computeConverted`)

Declared in `BinaryConversion.kt`:

```kotlin
public inline fun <T : IPrimitiveVal> computeConverted(
    left: IPrimitiveVal,
    right: IPrimitiveVal,
    convert: (IPrimitiveVal) -> T?,
    op: (T, T) -> IPrimitiveVal?,
): IPrimitiveVal?
```

Converts `left` and then `right` with `convert`, and returns `op(first, second)` when both conversions produce a non-null value. When either conversion returns `null`, `computeConverted` returns `null` without calling `op`. Both `convert` and `op` are inlined, so `op` runs at most once and the call allocates no closure object.

| `convert(left)` | `convert(right)` | Outcome |
|-----------------|------------------|---------|
| `null` | any | `null`; `op` is not called |
| non-null `first` | `null` | `null`; `op` is not called |
| non-null `first` | non-null `second` | `op(first, second)` |

## Numeric Zero Check (`IPrimitiveVal.isZero`)

Declared in `NumericZeroCheck.kt`:

**`IPrimitiveVal.isZero(): Boolean`** -- Returns `true` when the receiver is `IntVal` with `core == 0L` or `FloatVal` with `core == 0.0` (including `-0.0`), and `false` for every other Primitive Value (`FloatVal` `NaN`, nonzero numbers, `StrVal`, `BoolVal`, `NullVal`, `Unsure`). Performs a direct type check and numeric comparison with no allocation and no `BigDecimal`.

| Value | Result |
|-------|--------|
| `IntVal(0L)` | `true` |
| `FloatVal(0.0)`, `FloatVal(-0.0)` | `true` |
| `FloatVal(Double.NaN)`, `IntVal(1L)`, `FloatVal(1.5)` | `false` |
| `StrVal("0")`, `BoolVal.F`, `NullVal`, `Unsure.NUM` | `false` |

## Boolean Operations (`BoolVal`)

Declared in `BooleanOperations.kt`:

- **`operator fun BoolVal.not(): BoolVal`** -- Returns `BoolVal.T` when `core` is `false`, `BoolVal.F` when `core` is `true`.
- **`infix fun BoolVal.and(other: BoolVal): BoolVal`** -- Returns `BoolVal.T` when both `core` fields are `true`, `BoolVal.F` otherwise.
- **`infix fun BoolVal.or(other: BoolVal): BoolVal`** -- Returns `BoolVal.T` when either `core` field is `true`, `BoolVal.F` otherwise.
- **`infix fun BoolVal.xor(other: BoolVal): BoolVal`** -- Returns `BoolVal.T` when the two `core` fields differ, `BoolVal.F` otherwise.

Each operator reads `core` directly and selects the pre-allocated `BoolVal.T` or `BoolVal.F` singleton with no object allocation.

| Operation | `(T, T)` | `(T, F)` | `(F, T)` | `(F, F)` |
|-----------|----------|----------|----------|----------|
| `and` | `BoolVal.T` | `BoolVal.F` | `BoolVal.F` | `BoolVal.F` |
| `or` | `BoolVal.T` | `BoolVal.T` | `BoolVal.T` | `BoolVal.F` |
| `xor` | `BoolVal.F` | `BoolVal.T` | `BoolVal.T` | `BoolVal.F` |

| Input | `!input` |
|-------|----------|
| `BoolVal.T` | `BoolVal.F` |
| `BoolVal.F` | `BoolVal.T` |
