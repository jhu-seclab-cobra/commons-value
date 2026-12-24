package edu.jhu.cobra.commons.value

// Design: docs/design-counted-history.md#class--type-specifications

/**
 * An immutable counted history of keys over a persistent list of trees.
 *
 * A null [trees] root with [size] 0 denotes the empty history. [prepend] adds one entry in O(1) time while sharing
 * earlier trees; [counted], [equals] and [hashCode] traverse the entries linearly in [size].
 *
 * @property trees The nullable root link holding entries newest first.
 * @property size The number of entries in this history.
 */
public class CountedHistory<K>(
    public val trees: StoredTreeLink<CountedEntry<K>>?,
    public val size: Int,
) {
    /**
     * Returns a map of each key to its count in oldest-first order. When a key appears more than once, the newer
     * entry's count replaces the earlier one while the key keeps the position of its first occurrence.
     */
    public fun counted(): Map<K, Int> = trees.newestFirst().asReversed().associateTo(LinkedHashMap()) { it.key to it.count }

    override fun equals(other: Any?): Boolean =
        this === other ||
            (other is CountedHistory<*> && size == other.size && trees.newestFirst() == other.trees.newestFirst())

    override fun hashCode(): Int = trees.newestFirst().hashCode()

    public companion object {
        /**
         * Returns a new history with ([key], [count]) prepended before [before], sharing [before]'s trees and leaving
         * [before] unchanged. A null [before] starts a history of size 1.
         */
        public fun <K> prepend(
            before: CountedHistory<K>?,
            key: K,
            count: Int,
        ): CountedHistory<K> {
            val root = before?.trees.prepend(CountedEntry(key, count))
            return CountedHistory(root, (before?.size ?: 0) + 1)
        }

        /**
         * Builds a history by prepending the entries of [counted] in map iteration order so that the first map entry
         * is the oldest. An empty map yields size 0 and a null root.
         */
        public fun <K> from(counted: Map<K, Int>): CountedHistory<K> {
            var root: StoredTreeLink<CountedEntry<K>>? = null
            for ((key, count) in counted) {
                root = root.prepend(CountedEntry(key, count))
            }
            return CountedHistory(root, counted.size)
        }
    }
}
