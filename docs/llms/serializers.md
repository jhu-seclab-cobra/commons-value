# Serializers

> Serialize and deserialize `IValue` instances to `ByteArray`, `ByteBuffer`, or `CharBuffer`.

## Quick Start

```kotlin
import edu.jhu.cobra.commons.value.IntVal
import edu.jhu.cobra.commons.value.serializer.DftByteArraySerializerImpl

val serializer = DftByteArraySerializerImpl
val bytes = serializer.serialize(IntVal(42L))
val restored = serializer.deserialize(bytes)
```

## API

### Interface

- **`IValSerializer<Material : Any>`** -- Generic serialization interface. Methods: `serialize(IValue): Material`, `deserialize(Material): IValue`.
- **`ValFormatException : IllegalArgumentException`** -- Raised by `deserialize` on malformed material.

### Implementations

- **`DftByteArraySerializerImpl : IValSerializer<ByteArray>`** -- Singleton. Compact binary encoding to `ByteArray`.
- **`DftByteBufferSerializerImpl : IValSerializer<ByteBuffer>`** -- Singleton. Binary encoding to `ByteBuffer`.
- **`DftCharBufferSerializerImpl : IValSerializer<CharBuffer>`** -- Singleton that encodes each Value in the [text format for its kind](../design-serializer.md#dftcharbufferserializerimpl).

### Error Contract (all three implementations)

- `serialize` raises `IllegalArgumentException` when value nesting exceeds 1000 levels (including cyclic value graphs), a map key contains an unpaired UTF-16 surrogate, or a `StrVal` holds an unpaired surrogate outside U+DC80..U+DCFF.
- `deserialize` raises `ValFormatException` on malformed material: empty input, truncated or garbage data, invalid size or count prefixes, unknown Type Tag values, malformed UTF-8 in string or key bytes, a `STR_BYTES` payload whose bytes are all well-formed UTF-8, wrong delimiter characters (`DftCharBufferSerializerImpl`), trailing material after the value, or nesting beyond 1000 levels.

### Type Enum

- **`Type(byte: Byte, str: String)`** -- Type Tag enum. Entries: `NULL`, `STR`, `STR_BYTES`, `BOOL`, `BOOL_TRUE`, `BOOL_FALSE`, `UNSURE_ANY`, `UNSURE_STR`, `UNSURE_NUM`, `UNSURE_BOOL`, `INT`, `FLOAT`, `RANGE`, `LIST`, `SET`, `MAP`.

### Wire format helpers

- **`String.asHexInt(): Int`** — Parses unsigned hexadecimal bits. Invalid or out-of-range text raises `NumberFormatException`.
- **`Int.asHexString(): String`** — Renders the integer bits in hexadecimal.
- **`ByteBuffer.getArray(size: Int): ByteArray`** — Reads the requested bytes. A negative or excessive size raises `IllegalArgumentException`.
- **`ByteBuffer.getString(size: Int? = null): String`** — Reads strict UTF-8 using the given size or a four-byte prefix. An incomplete prefix raises `BufferUnderflowException`, an invalid size raises `IllegalArgumentException` and malformed text raises `CharacterCodingException`.
- **`byteBufferOf(vararg elements: Byte): ByteBuffer`** — Wraps the supplied bytes.
- **`ByteBuffer.put(type: Type): ByteBuffer`** — Writes one Type Tag byte. A full buffer raises `BufferOverflowException` and a read-only buffer raises `ReadOnlyBufferException`.
- **`String.asCharBuffer(): CharBuffer`** — Wraps a copy of the characters.
- **`CharBuffer.getBuffer(until: Char): CharBuffer`** — Copies up to the delimiter and consumes it if present. Otherwise copies the remainder.
- **`CharBuffer.getBuffer(size: Int): CharBuffer`** — Copies the requested characters. A negative or excessive size raises `IllegalArgumentException`.
- **`CharBuffer.getString(until: Char): String`** — Returns text before the delimiter and consumes it if present. Otherwise returns the remaining text.
- **`CharBuffer.getString(size: Int): String`** — Reads exactly the requested number of characters. A negative or excessive size raises `IllegalArgumentException`.

## Configuration

- No configuration is required.

## Gotchas

- `DftByteArraySerializerImpl` and `DftByteBufferSerializerImpl` use different binary layouts. Some primitive encodings coincide, but the formats are not interchangeable; use the serializer that owns the material.
- `DftByteBufferSerializerImpl` serializes `RangeVal` bounds as two `IntVal` values (`Long`-backed).
- `DftCharBufferSerializerImpl` uses hex-encoded element counts for collections and string lengths; hex prefixes parse as unsigned Int bit patterns; size validation rejects a decoded negative size or count.
- All three serializers are `object` singletons. No instantiation needed.
- Count the root at depth zero. The format limit is 1000. The [buffer serializers can exhaust the stack](../design-serializer.md#open-gaps) before checking excessive depth.
- `deserialize` rejects material left after a complete frame. In `DftByteArraySerializerImpl` a string consumes its entire window and a container reads entries to the end of its window.
- A `StrVal` holding an unpaired unit U+DC80..U+DCFF (a byte outside UTF-8) serializes under `STR_BYTES` and round-trips; reject or repair unpaired surrogates in map keys, and other unpaired surrogates in a `StrVal`, before `serialize`.
