# commons-value Design -- Byte Operations

Operations on the bytes that a string value stands for ([string representation](model.md#invariants)). The specifications define their steps and costs: [byte and ASCII operations](spec-byte-operations.md), [literal runs](spec-literal-runs.md) and [identity bytes](spec-identity-bytes.md).

## Design Overview

- **Classes**: None. Each operation is a top-level function.
- **Relationships**: Byte-wise inversion and pairwise mapping read `StrVal.toByteArray` and build the result through `ByteArray.strVal`. Literal matching compares `String.byteString` views.
- **Exceptions**: `IllegalArgumentException` from `matchesLiteralParts`.
- **Dependency roles**: Operations: all functions. The caller supplies the projections of its own part type and computes its own digest.

## Function Specifications

### Byte and ASCII operations

Code: `ByteOperations.kt`

| Declaration | Responsibility |
|-------------|----------------|
| `String.asciiFold(): String` | [ASCII folding](spec-byte-operations.md#ascii-folding-stringasciifold) |
| `String.byteString(): String` | [Byte view](spec-byte-operations.md#byte-view-stringbytestring) |
| `StrVal.bytewiseNot(): StrVal` | [Byte-wise inversion](spec-byte-operations.md#byte-wise-inversion-strvalbytewisenot) |
| `StrVal.zipBytes(other, shorter, combine): StrVal` | [Pairwise byte mapping](spec-byte-operations.md#pairwise-byte-mapping-strvalzipbytes); inline, so the byte loop calls no function object |

### Literal runs

Code: `LiteralRuns.kt`

The caller's part type stays opaque: `literalText` returns the text of a literal part and `null` for any other part.

| Declaration | Responsibility |
|-------------|----------------|
| `mergeLiteralRuns(parts: List<T>, literalText: (T) -> String?, makeLiteral: (String) -> T): List<T>` | [Merge literal runs](spec-literal-runs.md#merge-literal-runs-mergeliteralruns) |
| `String.matchesLiteralParts(parts: List<T>, literalText: (T) -> String?): Boolean` | [Anchored byte matching](spec-literal-runs.md#anchored-byte-matching-stringmatchesliteralparts) |

### Identity bytes

Code: `IdentityBytes.kt`

**Responsibility:** The public operations of the [identity byte table](spec-identity-bytes.md#operations). One private walk visits the unpaired surrogates of a text for the encoding and for the internal `String.hasKeptSurrogate`; it and the escape pair units by `hasSurrogatePairAt`.

## Exception / Error Types

`IllegalArgumentException`: two literal parts of `matchesLiteralParts` are adjacent.

## Caller Examples

```kotlin
val text = listOf<String?>("a", "b", null)
val merged = mergeLiteralRuns(text, { it }, { it })
check(merged == listOf("ab", null))
check("ab_c".matchesLiteralParts(merged) { it })
```
