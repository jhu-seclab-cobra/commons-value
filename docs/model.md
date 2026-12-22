# commons-value Domain Model

## Entities

| Entity | Semantic role | Exists when |
|--------|---------------|-------------|
| [Value](glossary/glossary-values.md#value) | Supplies the common type exchanged between modules. | Only as one of its concrete primitive or collection kinds. |
| [Primitive Value](glossary/glossary-values.md#primitive-value) | Lets consumers distinguish scalar content from nested containers. | Created from a platform primitive, parsed from text, or decoded from material. |
| [Collection Value](glossary/glossary-values.md#collection-value) | Groups nested values under collection-specific operations. | Created empty, from existing values, or decoded from material; a range exists for any two integer bounds. |
| [Uncertain Value](glossary/glossary-values.md#uncertain-value) | Supplies unknown primitive content for consumer pattern matching. | Selected by placeholder identifier, inferred from an example primitive, or chosen by kind. |
| [Type Tag](glossary/glossary-values.md#type-tag) | Selects the interpretation of an encoded payload. | Fixed set declared by the serialization format; one or more per value kind. |
| [Persistent list of trees](glossary/glossary-values.md#persistent-list-of-trees) | Preserves each version of an ordered sequence. | Empty or rooted at the first tree. |

## Relations

| Relation | Direction | Cardinality | Meaning |
|----------|-----------|-------------|---------|
| contains | Collection Value → Value | Zero or more for lists, sets and maps, two for ranges | Lists, sets and maps can nest. A range has two integer bounds. |
| converts-to | Platform type → Value | many-to-one | One-way mapping from platform-native types to Value instances |
| serializes-as | Value → material | One output per supported input | For a fixed serializer and iteration order, each serializable Value produces one encoding. |
| decodes-to | material → Value | Many-to-one | Each input accepted by a serializer yields one Value. Different [length spellings](design-serializer.md#dftcharbufferserializerimpl) can yield the same string. |

## Invariants

- The value hierarchy is closed: every value is either a Primitive Value or a Collection Value.
- The primitive family has exactly six kinds: string, integer, floating-point, boolean, null, uncertain.
- The collection family has exactly four kinds: ordered list, unique set, string-keyed map, integer range.
- Boolean values have exactly two instances (true, false). The null value has exactly one instance.
- Integer values are 64-bit signed integers. Floating-point values are 64-bit IEEE 754 floats. No other numeric widths exist.
- Map keys are strings only. Map values are any value (recursive nesting).
- Every serialized value begins with a Type Tag.
- Type Tag values are unique: no two tags share a binary or text encoding.
- Every Type Tag identifies exactly one value kind; a kind may own several tags (boolean encodings differ by material format; a string holding a byte outside UTF-8 has its own tag).
- Serialization round-trip preserves exact value kind: serialize then deserialize yields a value equal to the original.
- Two integer values with equal content are equal. Two floating-point values with equal content are equal.
- Comparison defines a total preorder on Primitive Value instances and a total order on their comparison-equivalence classes. Kinds rank null < boolean < numeric < string < uncertain. The two numeric kinds order as one family by exact numeric value, with NaN above every number. Equal-valued members of different numeric kinds compare as equivalent yet remain distinct values.
- Supported Value graphs are acyclic and may share descendants; copying and serialization visit each occurrence and do not preserve sharing identity.
- The maximum supported depth of any Value occurrence is 1000, counting the root as zero. Serialization, deserialization and [structural copying](spec-copy.md#steps) must reject deeper inputs. See the [copy implementation gap](design-collection.md#open-gaps).
- The [canonical text of a byte sequence](design-conversions.md#primitiveconversions-extension-functions) contains one character per well-formed UTF-8 sequence and one unpaired unit U+DCXX per remaining byte XX in 80..FF. Converting this text back to bytes preserves the sequence.
- A string formed from text preserves each unpaired surrogate outside U+DC80..U+DCFF. Its [byte representation](design-primitive.md#strval) uses three generalized UTF-8 bytes per such surrogate. Decoding bytes never produces such a surrogate, and serialization rejects any string that contains one.
- Map keys are well-formed UTF-16 text: serialization rejects a key holding an unpaired surrogate.
- Deserialization consumes its material exactly: a well-formed encoding followed by trailing content is malformed.

### Persistent list of trees

- A tree's weight is its entry count. It lies between 1 and 2³¹ − 1 inclusive and is one less than a power of two.
- A tree of weight 1 has no children. A tree of greater weight w has two children of weight (w − 1) / 2.
- Weights increase strictly from the first tree to the last, except that the first two may be equal.
- Reading each tree in preorder from first to last gives the entries from newest to oldest.
- Each retained version shares only entries and structure that its owner keeps stable.

See the [concepts](concept.md), [Value types](design-primitive.md) and [tree operations](design-trees.md).
