# Persistent list of trees

The [Persistent list of trees](glossary/glossary-values.md#persistent-list-of-trees) follows the [weight and order invariants](model.md#invariants). Costs exclude caller operations on entries.

## Prepend

**Problem** — Given a valid sequence and a new entry, produce a version with the new entry first and preserve the previous version.

**Steps**

1. Read the first two links, stopping at the end. For an encoded link check its length and weight.
2. If both exist and their weights are equal, compute twice that weight plus one. Reject overflow before encoding the entry. Make a tree with the new entry at its root and the first and second trees as its left and right children. Link it to the suffix after both.
3. Otherwise link a new single-entry tree to the original sequence, including when it is empty.

**Invariants** — A join consumes the only possible equal pair. The next larger legal weight is the joined weight, so the result can tie only at the front. A new leaf can tie only with a leading leaf. Both cases preserve the old preorder after the new entry.

**Termination** — At most two links are inspected.

**Complexity** — O(1) time and space. At most six old fields are read. One tree and one link are created, plus an empty list for an absent encoded suffix.

## Decode and read

**Problem** — Convert an encoded sequence into a typed root, rejecting malformed structure before returning it. A read of that root must yield the same entry order as capture.

**Steps**

1. Start at the first link. Stop at an empty list. Check each link's length, weight and order, allowing equality only at the second link.
2. Check the tree against its weight. Capture the first entry, then check and capture the left and right children in that order for a nonleaf. Reject any other number of children.
3. Retain the completed tree and its weight. Repeat from the suffix. Construct links in reverse order onto an empty root.
4. For a read, visit each linked tree in order, emitting its root entry before its left and right subtrees. An empty root yields no entries.

**Invariants** — Each completed tree has exactly its declared weight. Linking in reverse restores the input order. Capture and reading visit each occurrence once.

**Termination** — Each suffix consumes one link and weights increase after the second link. Child weights halve with rounding down, limiting recursion to 31 levels.

**Complexity** — For n entries, decoding and reading each take O(n) time and O(n) result space. Auxiliary space is O(log(n + 1)) for links and traversal depth.
