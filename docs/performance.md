# commons-value — Performance Measurement

## Entry Point

Run the configured performance suite from the repository root:

```sh
./gradlew :jhu-seclab-cobra-commons-value:performanceTest
```

The task selects tests tagged performance and runs with its declared heap settings.
The suite covers primitive, mixed and collection serialization, deserialization, serialized sizes and Value construction.

## Measurement Contract

- Consume every measured result so that JVM optimization cannot remove the work.
- Compare revisions with identical input seeds, JDK, heap settings and warm-up; report the spread across runs.
- Report allocation with an allocation profiler; a heap delta after GC is not allocation per operation.
- Keep measurements and revision identities outside product documentation.
- [Serializer Open Gaps](design-serializer.md#open-gaps) states the limitations of the existing benchmark and recursive implementation.

## Boundary ownership

- Capture nested values with shared descendants. Vary the number of shared descendants and the expanded payload size. After capture, mutate the original through a caller alias and mutate one copy returned by a public read.
- Count copied occurrences, allocations, repeated hashing and equality checks, and bytes of shared content retained.
- Stop if either mutation affects the captured content or another copy. Check that copies with identical content compare equal and have the same hash code.

## Adapter round trips

- Exercise each serializer with the consuming schema adapter. Cover empty containers, nesting up to and beyond the depth limit, shared mutable descendants, every Type Tag supported by that serializer and malformed material.
- Count encoded and decoded occurrences, bytes and allocations. Measure the intermediate material retained by each component separately.
- For valid inputs, check that the round trip preserves content, Type Tags and schema-defined references. Stop on a mismatch, an exposed mutable alias or a failure to reject invalid input before exposing the result.
