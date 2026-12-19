/*
 * Counted history of keys over a persistent list of trees.
 * - `should represent an empty history with null trees and zero size` — direct and map-built empty history.
 * - `should prepend entries while sharing earlier trees by identity` — O(1) sharing across leaf, join and 4096 prepends.
 * - `should read entries oldest first in counted` — oldest-first map iteration order.
 * - `should build from a map in iteration order and round trip distinct keys` — map order preservation and round-trip.
 * - `should keep repeated keys in trees and replace counts at first position` — duplicate prepend and map resolution.
 * - `should compare and hash by size and newest-first entries` — equality and hash across build sequences and mismatches.
 */
package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

internal class CountedHistoryTest {
    @Test
    fun `should represent an empty history with null trees and zero size`() {
        val direct = CountedHistory<String>(null, 0)
        val fromMap = CountedHistory.from(emptyMap<String, Int>())

        assertNull(direct.trees)
        assertEquals(0, direct.size)
        assertEquals(emptyMap(), direct.counted())
        assertNull(fromMap.trees)
        assertEquals(0, fromMap.size)
        assertEquals(direct, fromMap)
        assertEquals(direct.hashCode(), fromMap.hashCode())
    }

    @Test
    fun `should prepend entries while sharing earlier trees by identity`() {
        val one = CountedHistory.prepend(null, "a", 1)
        val two = CountedHistory.prepend(one, "b", 2)
        val three = CountedHistory.prepend(two, "c", 3)

        assertEquals(1, one.size)
        assertEquals(2, two.size)
        assertEquals(3, three.size)
        assertSame(one.trees, checkNotNull(two.trees).rest)
        assertSame(checkNotNull(two.trees).tree, checkNotNull(three.trees).tree.left)
        assertSame(checkNotNull(one.trees).tree, checkNotNull(three.trees).tree.right)
        assertEquals(listOf(CountedEntry("a", 1)), one.trees.newestFirst())
        assertEquals(listOf(CountedEntry("b", 2), CountedEntry("a", 1)), two.trees.newestFirst())

        var history: CountedHistory<Int>? = null
        var snapshot: CountedHistory<Int>? = null
        for (i in 1..4096) {
            history = CountedHistory.prepend(history, i, i * 10)
            if (i == 2048) snapshot = history
        }
        val finalHistory = checkNotNull(history)
        val mid = checkNotNull(snapshot)
        val next = CountedHistory.prepend(mid, 9999, 7)

        assertEquals(4096, finalHistory.size)
        assertEquals(2048, mid.size)
        assertEquals(2049, next.size)
        assertEquals(CountedEntry(2048, 20480), checkNotNull(mid.trees).tree.entry)
        val midFirst = checkNotNull(mid.trees)
        val midSecond = midFirst.rest
        val nextFirst = checkNotNull(next.trees)
        if (midSecond != null && midFirst.weight == midSecond.weight) {
            assertSame(midFirst.tree, nextFirst.tree.left)
            assertSame(midSecond.tree, nextFirst.tree.right)
            assertSame(midSecond.rest, nextFirst.rest)
        } else {
            assertSame(midFirst, nextFirst.rest)
        }
    }

    @Test
    fun `should read entries oldest first in counted`() {
        val history =
            CountedHistory.prepend(
                CountedHistory.prepend(
                    CountedHistory.prepend(null, "first", 1),
                    "second",
                    2,
                ),
                "third",
                3,
            )

        assertEquals(
            listOf("first" to 1, "second" to 2, "third" to 3),
            history.counted().entries.map { it.key to it.value },
        )
    }

    @Test
    fun `should build from a map in iteration order and round trip distinct keys`() {
        val input = linkedMapOf("x" to 10, "y" to 0, "z" to 4)
        val history = CountedHistory.from(input)

        assertEquals(3, history.size)
        assertEquals(
            listOf(CountedEntry("z", 4), CountedEntry("y", 0), CountedEntry("x", 10)),
            history.trees.newestFirst(),
        )
        assertEquals(
            listOf("x" to 10, "y" to 0, "z" to 4),
            history.counted().entries.map { it.key to it.value },
        )
        assertEquals(history, CountedHistory.from(history.counted()))
    }

    @Test
    fun `should keep repeated keys in trees and replace counts at first position`() {
        val first = CountedHistory.prepend(null, "a", 1)
        val second = CountedHistory.prepend(first, "b", 2)
        val repeated = CountedHistory.prepend(second, "a", 5)

        assertEquals(3, repeated.size)
        assertEquals(
            listOf(CountedEntry("a", 5), CountedEntry("b", 2), CountedEntry("a", 1)),
            repeated.trees.newestFirst(),
        )
        assertEquals(
            listOf("a" to 5, "b" to 2),
            repeated.counted().entries.map { it.key to it.value },
        )
    }

    @Test
    fun `should compare and hash by size and newest-first entries`() {
        val viaPrepend = CountedHistory.prepend(CountedHistory.prepend(null, "a", 1), "b", 2)
        val viaFrom = CountedHistory.from(linkedMapOf("a" to 1, "b" to 2))
        val differentKey = CountedHistory.from(linkedMapOf("a" to 1, "c" to 2))
        val differentCount = CountedHistory.from(linkedMapOf("a" to 1, "b" to 3))
        val differentOrder = CountedHistory.from(linkedMapOf("b" to 2, "a" to 1))
        val differentSize = CountedHistory(viaPrepend.trees, viaPrepend.size + 1)

        assertEquals(viaPrepend, viaPrepend)
        assertEquals(viaPrepend, viaFrom)
        assertEquals(viaPrepend.hashCode(), viaFrom.hashCode())
        assertEquals(viaPrepend.trees.newestFirst().hashCode(), viaPrepend.hashCode())
        assertNotEquals(viaPrepend, differentKey)
        assertNotEquals(viaPrepend, differentCount)
        assertNotEquals(viaPrepend, differentOrder)
        assertNotEquals(viaPrepend, differentSize)
        assertNotEquals<Any?>(viaPrepend, "not a history")
        assertNotEquals<Any?>(viaPrepend, null)
    }
}
