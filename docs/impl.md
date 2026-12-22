# commons-value Implementation

## Libraries

- No runtime dependencies beyond Kotlin stdlib and the JDK; they cover parsing and buffers.

## Developer Instructions

- Parse integer text with `String.intVal` for [`IntVal`](design-primitive.md#intval) and floating-point text with `String.floatVal` for [`FloatVal`](design-primitive.md#floatval).
- Handle `NumberFormatException` when [numeric input](design-conversions.md#numericconversions-extension-properties) can be invalid.
- Value instances model no source language's type system: language-specific semantics (type juggling, casting, overflow behavior, narrower integer types) belong in the consuming analysis module's adapter layer.

## Design-specific

### design-collection.md

- [@kotlin] `class ListVal(...) : ICollectionVal, MutableList<IValue> by core` — delegation does not forward `equals`/`hashCode`/`toString`; keep the explicit overrides.
- [@kotlin] For `listVal += x`, `MutableCollection.plusAssign` applies because the result of `Collection.plus` cannot be assigned to a `ListVal` variable. See the [mutable collection contract](design-collection.md#mutable-collection-contract-listval-setval-mapval).
- [@kotlin] Delegated `subList` returns the backing `ArrayList`'s live view (`MutableList<IValue>`), not a copy.

### design-primitive.md / design-collection.md (exact numeric compare)

- [@jdk] `BigDecimal(long)` / `BigDecimal(double)` + `compareTo` — exact cross-kind comparison; fast path `Long.toDouble()` is lossless when `abs(long) <= 2^53`.
- [@jdk] `BigDecimal(Double)` throws `NumberFormatException` on NaN/infinity — branch on `Double.isFinite` first.

### design-serializer.md

- [@kotlin] `Char.isHighSurrogate()` and `Char.isLowSurrogate()` classify UTF-16 units. See [string encoding](design-primitive.md#strval).
- [@jdk] `ByteBuffer.get` throws `BufferUnderflowException` (extends `RuntimeException`, not `IllegalArgumentException`) — wrap at the `deserialize` boundary into `ValFormatException`.
