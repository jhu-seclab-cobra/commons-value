# commons-value Design -- Serializers

Part of [commons-value design](design-primitive.md). Specifies the `IValSerializer` interface and implementations.

---

## Design Overview

Public IValSerializer implementations and Type are in edu.jhu.cobra.commons.value.serializer, module commons-value. The three stateless objects own distinct material formats and use internal WireValidation helpers. The algorithm owner is [serialization](spec-serialization.md). Graph and consumer adapters own conversion of their immutable structural records to and from `IValue`, including schema/version checks and reference interpretation; the serializers retain their existing tags and material formats. Structural records do not become Value subclasses. Adapters reject malformed shapes before making decoded records visible.

## Class / Type Specifications

### IValSerializer\<Material : Any\>

Code: `serializer/IValSerializer.kt`

**Responsibility:** Interface defining serialization and deserialization of IValue to/from a material format. `Material` is upper-bounded by `Any` (non-nullable). Declares `ValFormatException`, the single malformed-input error type.

**Methods:**

| Method | Behavior | Input | Output | Errors |
|--------|----------|-------|--------|--------|
| `serialize(value: IValue)` | Encodes value into material format | `value: IValue` | `Material` | `IllegalArgumentException` on nesting deeper than `MAX_NESTING_DEPTH`, a map key with unpaired surrogates, or a string value holding an unpaired surrogate outside U+DC80..U+DCFF |
| `deserialize(material: Material)` | Decodes material into IValue; consumes the material exactly | `material: Material` | `IValue` | `ValFormatException` on any malformed material |

**Deserialization contract (all implementations):**
- Every malformed-material failure raises `ValFormatException`: unknown tag, truncated payload, invalid size/count prefix, unparsable number, malformed UTF-8 in string or key bytes, a string-bytes payload whose bytes are all well-formed UTF-8, an unpaired surrogate in a char-buffer string or key, nesting deeper than `MAX_NESTING_DEPTH`, empty/exhausted material, trailing material after the top-level value. Underlying `BufferUnderflowException`/`NumberFormatException`/`CharacterCodingException` are wrapped at the serializer boundary, never leaked.
- Full consumption: after decoding the top-level value, remaining material is malformed.
- Nested length-prefixed parses assert that the nested decode consumed its window exactly (position equals window end).

---

### ValFormatException

**Responsibility:** Signals malformed serialized material. Extends `IllegalArgumentException`; carries the original cause when wrapping a lower-level exception. Declared in `IValSerializer.kt`.

---

### DftByteArraySerializerImpl

Code: `serializer/DftByteArraySerializerImpl.kt`

**Responsibility:** Stateless singleton serializer converting IValue to/from `ByteArray` using binary format with type-byte prefix.

**Serialization Format:** `[type_byte][payload_bytes]`. Lists and sets use size-prefixed element blocks. Maps encode key bytes and value bytes with size prefixes. Ranges encode a size prefix for the first bound followed by two tagged 8-byte Longs. Strings carry no length prefix: the payload extends to the end of the value's window. A string payload is the bytes of `StrVal.toByteArray()`, read back by `ByteArray.strVal`: a string without an unpaired unit U+DC80..U+DCFF is `[STR][payload]`, its UTF-8 bytes, and a string holding one is `[STR_BYTES][payload]`.

---

### DftByteBufferSerializerImpl

Code: `serializer/DftByteBufferSerializerImpl.kt`

**Responsibility:** Stateless singleton serializer converting IValue to/from `ByteBuffer` using binary format with type-byte prefix and element count for collections.

**Serialization Format:** `[type_byte][count (for collections)][elements]`. Strings are length-prefixed, and a string payload is the bytes of `StrVal.toByteArray()`, read back by `ByteArray.strVal`: a string without an unpaired unit U+DC80..U+DCFF is `[STR][Int length][payload]`, its UTF-8 bytes, and a string holding one is `[STR_BYTES][Int length][payload]`. Booleans use distinct type bytes (BOOL_TRUE/BOOL_FALSE). IntVal serializes as 8-byte Long. FloatVal serializes as 8-byte Double. Ranges store two tagged 8-byte Longs (INT tag before each bound).

---

### DftCharBufferSerializerImpl

Code: `serializer/DftCharBufferSerializerImpl.kt`, `serializer/StrBytesFrame.kt`

**Responsibility:** Stateless singleton serializer converting IValue to/from `CharBuffer` using human-readable text format.

**Serialization Format:** Null, boolean and uncertain forms carry only a Type Tag and a colon. Numbers and ranges end with a colon. Lists, sets and maps carry a hexadecimal element count.

- `Str:<hex UTF-16 length>:<text>` carries well-formed UTF-16 text. A map key must use this frame followed by `=`.
- `StrB:<hex byte count>:<hex bytes>` carries a string with an unpaired unit U+DC80..U+DCFF. Each byte of `StrVal.toByteArray()` occupies two lowercase hexadecimal digits.
- The encoder writes lengths and counts in lowercase hexadecimal without a sign or leading zeros. The decoder requires this spelling for the `StrB` byte count, so each string it reads has one `StrB` material. For `Str` lengths and container counts it accepts unsigned hexadecimal spellings allowed by `String.asHexInt()`, including uppercase digits and leading zeros, subject to [size validation](#wirevalidation-validation-helpers).

---

### Type

Code: `serializer/Type.kt`

**Responsibility:** Enum mapping each value type to a unique byte tag and string label for serialization.

**State/Fields:**
- `byte: Byte` — Binary Type Tag.
- `str: String` — String type label.

**Entries:** NULL(10), STR(20), STR_BYTES(21, "StrB"), BOOL(30), BOOL_TRUE(31), BOOL_FALSE(32), UNSURE_ANY(40), UNSURE_STR(41), UNSURE_NUM(42), UNSURE_BOOL(43), INT(57, "IntV"), FLOAT(58, "FloatV"), RANGE(60), LIST(70), SET(71), MAP(80).

`Type` owns the wire-format tag vocabulary: every tag a serializer emits or decodes is declared here, and no serializer defines tags of its own. Boolean tags are split by implementation: the byte-array serializer emits BOOL with a payload byte; the byte-buffer and char-buffer serializers emit the payload-free BOOL_TRUE / BOOL_FALSE tags.

**Serialization notes:** Binary formats use eight payload bytes for each `IntVal` or `FloatVal`. See [text encoding](#dftcharbufferserializerimpl) for character buffers.

---

## Function Specifications

### WireValidation (validation helpers)

Code: `serializer/WireValidation.kt`

Internal validation helpers shared by the serializer implementations.

**`MAX_NESTING_DEPTH` (internal const, value 1000)** -- Maximum supported Value-occurrence depth, with the root at depth zero. Declared in `IValue.kt` with `checkNestingDepth(depth: Int): Int`; serializers check every occurrence and copy traversal checks mutable containers. The accepted bound is shared by copying and serialization; [collection Open Gaps](design-collection.md#open-gaps) records the copy implementation difference at immutable leaves. The bound limits recursive stack use and rejects cyclic Value graphs.

**`String.requireWellFormedUtf16(): String`** -- Returns the receiver; throws `IllegalArgumentException` when the string contains an unpaired UTF-16 surrogate. Called by all three serializers before encoding a map key, and by the char-buffer serializer on each decoded `Str` payload.

**`StrVal.stringTag(): Type`** -- The tag of a string value's frame: `STR_BYTES` when `core` holds an unpaired unit U+DC80..U+DCFF and `STR` otherwise; throws `IllegalArgumentException` when `core` holds an unpaired surrogate outside U+DC80..U+DCFF, whose bytes read back as another value. The three serializers select the frame of every string value through it.

**`StrVal.holdsByteOutsideUtf8(): Boolean`** -- Reports whether `core` contains an unpaired unit U+DC80..U+DCFF. Decoding requires `true` for `STR_BYTES` and `false` for binary `STR`. Each serializable string has one Type Tag even when the [text format](#dftcharbufferserializerimpl) accepts several spellings of its length.

**`decodeMaterial(block: () -> T): T`** -- Runs a deserialization body and rethrows every decoding failure (`BufferUnderflowException`, `NumberFormatException`, `CharacterCodingException`, `IllegalArgumentException`) as `ValFormatException` with the original cause. Wraps the body of every `deserialize` implementation.

**`checkSizePrefix(size: Int, remaining: Int, context: String): Int`** -- Returns the validated size; throws `IllegalArgumentException` when a decoded size or count prefix is negative or exceeds the remaining material.

**`requireDecodedType<T : IValue>(value: IValue, context: String): T`** — Returns `value` as `T` or throws `IllegalArgumentException` on a type mismatch. Both binary decoders require `IntVal` for each range bound.

### WireFormat (extension functions)

Code: `serializer/WireFormat.kt`

Buffer and encoding helpers shared by the serializer implementations.

**`String.asHexInt(): Int`** -- Parses a hexadecimal string to Int as unsigned, so every `Int.asHexString()` output round-trips (including 8-digit renderings of negative values). Throws `NumberFormatException` on invalid input.

**`Int.asHexString(): String`** -- Converts Int to its hexadecimal string form.

**`ByteBuffer.getArray(size: Int): ByteArray`** -- Reads `size` bytes into a new array. Throws `IllegalArgumentException` when `size` is negative or exceeds remaining bytes.

**`ByteBuffer.getString(size: Int? = null): String`** -- Reads a string of `size` bytes; when `size` is null, reads an Int length prefix first. Throws `IllegalArgumentException` on invalid size, `CharacterCodingException` on malformed UTF-8.

**`byteBufferOf(vararg elements: Byte): ByteBuffer`** -- Wraps the given bytes in a ByteBuffer.

**`ByteBuffer.put(type: Type): ByteBuffer`** -- Writes the type's tag byte; returns the buffer for chaining. Throws `BufferOverflowException` when no space remains.

**`String.asCharBuffer(): CharBuffer`** -- Copies the string into a CharBuffer.

**`CharBuffer.getBuffer(until: Char): CharBuffer` / `CharBuffer.getString(until: Char): String`** -- Reads characters up to `until` (delimiter consumed, excluded from result); reads all remaining characters when the delimiter is absent.

**`CharBuffer.getBuffer(size: Int): CharBuffer` / `CharBuffer.getString(size: Int): String`** -- Reads exactly `size` characters. Throws `IllegalArgumentException` when `size` is negative or exceeds remaining characters.

## Exception / Error Types

See [the shared error contract](design-conversions.md#exception--error-types) for construction, conversion and material failures.

## Caller Examples

```kotlin
import edu.jhu.cobra.commons.value.IntVal
import edu.jhu.cobra.commons.value.serializer.DftByteArraySerializerImpl
val material = DftByteArraySerializerImpl.serialize(IntVal(1L))
val result = DftByteArraySerializerImpl.deserialize(material)
result
```

## Open Gaps

- **Adapter round trips.** How much memory do the serializer and the consuming schema adapter each allocate, and how much intermediate material do they retain during a [round trip](performance.md#adapter-round-trips)?

- The serializers recurse through nested containers and may retain intermediate material at multiple depths; [the specification](spec-serialization.md#complexity) bounds this work in terms of expanded occurrences and bytes, rather than distinct object identities.
- Buffer serializers below the depth bound: `DftByteBufferSerializerImpl` and `DftCharBufferSerializerImpl` throw `StackOverflowError` on a Value nested deeper than `MAX_NESTING_DEPTH` and on a cyclic list, where `serialize` must throw `IllegalArgumentException`. Their recursion exhausts the default thread stack before an occurrence at depth 1001 is checked. The two cases of `IValSerializerCollectionTest` (`should throw IllegalArgumentException when serialized nesting exceeds limit`, `should throw IllegalArgumentException when serializing cyclic value graph`) fail for these two serializers and pass for the third. Whether the bound drops or the two serializers stop recursing per occurrence is undecided.
- SerializerPerformanceTest discards timed results and uses heap deltas after GC; those measurements do not establish allocation per operation or a current throughput comparison.
- **Range depth.** The model requires “Serialization round-trip preserves exact value kind: serialize then deserialize yields a value equal to the original.” Place `RangeVal(1L, 2L)` inside 1000 nested singleton lists. With sufficient stack space, both binary writers check the range at depth 1000 and write its bounds directly (`DftByteArraySerializerImpl.kt:45,81-89`, `DftByteBufferSerializerImpl.kt:41,90-98`). Both readers try to decode the first bound at depth 1001 (`DftByteArraySerializerImpl.kt:162,208-213`, `DftByteBufferSerializerImpl.kt:153,199-203`), which exceeds the limit in `IValue.kt:31,34-35`. At what depth should both directions count the bounds?
- **Final colon.** The specification requires “Decode each child within its window or count boundary, advancing depth and verifying required delimiters.” The character format states “Null, boolean and uncertain forms carry only a Type Tag and a colon. Numbers and ranges end with a colon.” The writer emits `Null:` and `IntV:1:`, but the reader accepts `Null` and `IntV:1` (`DftCharBufferSerializerImpl.kt:63-64,88-89,162-164,174-177,195-197`). When the colon is absent, `getString` consumes the remaining characters (`WireFormat.kt:130-135,159`). Should the reader reject these incomplete values?
