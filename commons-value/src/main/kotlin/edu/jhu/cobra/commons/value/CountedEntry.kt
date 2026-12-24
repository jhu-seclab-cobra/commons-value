package edu.jhu.cobra.commons.value

// Design: docs/design-counted-history.md#class--type-specifications

/**
 * One immutable key and integer count stored in a [CountedHistory].
 *
 * @property key The stored key.
 * @property count The integer count recorded with [key].
 */
public data class CountedEntry<out K>(
    public val key: K,
    public val count: Int,
)
