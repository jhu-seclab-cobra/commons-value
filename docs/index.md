# commons-value — documentation index

| File | Content |
|------|---------|
| [concept.md](concept.md) | Problem context, Value concepts, and cross-module data exchange scenarios |
| [model.md](model.md) | Value type hierarchy, relations, invariants, and type constraints |
| [design-collection.md](design-collection.md) | Collection Value type specifications and mutable collection contract |
| [design-conversions.md](design-conversions.md) | Conversion extension functions, range checks, and exception types |
| [design-primitive.md](design-primitive.md) | Design overview and Primitive Value type specifications |
| [design-serializer.md](design-serializer.md) | IValSerializer interface, serializer implementations, and wire-format helpers |
| [design-trees.md](design-trees.md) | Typed roots, checked list reads and entry conversion |
| [design-float-truncation.md](design-float-truncation.md) | Checked floating-point truncation to a signed integer |
| [design-counted-history.md](design-counted-history.md) | Immutable counted key entries and persistent history over StoredTreeLink |
| [design-split-runs.md](design-split-runs.md) | Caller interface for splitting text runs |
| [design-primitive-operations.md](design-primitive-operations.md) | Binary conversion, numeric zero check and Boolean operations on primitives |
| [design-bounded-join.md](design-bounded-join.md) | Bounded join types and policy |
| [design-byte-operations.md](design-byte-operations.md) | Byte operations, literal runs and identity bytes |
| [design-sequences.md](design-sequences.md) | Combinations, ordered comparison and structural order |
| [spec-copy.md](spec-copy.md) | Structural copying of nested values |
| [spec-serialization.md](spec-serialization.md) | Encoding, decoding and validation of complete frames |
| [spec-trees.md](spec-trees.md) | Weighted prepend, checked decoding and preorder traversal |
| [spec-value-order.md](spec-value-order.md) | Structural order of absent values, integers, text and lists |
| [spec-decimal-prefix.md](spec-decimal-prefix.md) | Longest signed decimal prefix of a text |
| [spec-checked-power.md](spec-checked-power.md) | Square and multiply of signed 64-bit words with an overflow continuation |
| [spec-combinations.md](spec-combinations.md) | Operand combination enumeration, one tuple at a time |
| [spec-ordered-comparison.md](spec-ordered-comparison.md) | Ordered fold of element comparison outcomes |
| [spec-byte-operations.md](spec-byte-operations.md) | ASCII folding, byte view, byte-wise inversion and pairwise byte mapping |
| [spec-literal-runs.md](spec-literal-runs.md) | Canonical literal-run merging and anchored byte matching with gaps |
| [spec-bounded-join.md](spec-bounded-join.md) | Exact member sets, retained members and summaries |
| [spec-identity-bytes.md](spec-identity-bytes.md) | Identity bytes, length frames and record escaping |
| [spec-counted-history.md](spec-counted-history.md) | Counted history construction, traversal and equality |
| [spec-split-runs.md](spec-split-runs.md) | Specification for splitting text runs while keeping opaque items whole |
| [impl.md](impl.md) | Runtime dependency policy and developer instructions |
| [glossary/index.md](glossary/index.md) | Value terminology and retired names |
| [llms.txt](llms.txt) | Agent-facing API index linking llms/ module docs |
| [llms/index.md](llms/index.md) | Usage guides for values, conversions and serialization |
| [performance.md](performance.md) | Performance suite and measurement contract for serialization and capture |
| [references.bib](references.bib) | Kotlin and Java API sources |
