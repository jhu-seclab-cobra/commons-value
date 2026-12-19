package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests for [forEachCombination], one per distinct behavior of the spec in `docs/spec-combinations.md`.
 *
 * - `should yield combinations in group order` — rightmost group advances fastest across all choices
 * - `should yield no combination when any group is empty` — empty group at any position stops enumeration
 * - `should yield one combination at a time` — early exit stops before generating later tuples
 * - `should yield one empty combination for zero groups` — empty product yields the single empty tuple
 */
internal class CombinationsTest {
    @Test
    fun `should yield combinations in group order`() {
        val visited = ArrayList<List<String>>()
        forEachCombination(listOf(listOf("a", "b"), listOf("1", "2"))) { visited += it }
        assertEquals(
            listOf(
                listOf("a", "1"),
                listOf("a", "2"),
                listOf("b", "1"),
                listOf("b", "2"),
            ),
            visited,
        )
    }

    @Test
    fun `should yield no combination when any group is empty`() {
        val visited = ArrayList<List<Int>>()
        forEachCombination(listOf(emptyList(), listOf(1, 2))) { visited += it }
        forEachCombination(listOf(listOf(1, 2), emptyList(), listOf(3))) { visited += it }
        forEachCombination(listOf(listOf(1), emptyList())) { visited += it }
        assertEquals(emptyList(), visited)
    }

    @Test
    fun `should yield one combination at a time`() {
        val visited = ArrayList<List<Int>>()

        fun takeTwo() {
            forEachCombination(listOf(listOf(1, 2), listOf(10, 20, 30))) { tuple ->
                visited += tuple
                if (visited.size == 2) return
            }
        }
        takeTwo()
        assertEquals(listOf(listOf(1, 10), listOf(1, 20)), visited)
    }

    @Test
    fun `should yield one empty combination for zero groups`() {
        val visited = ArrayList<List<Int>>()
        forEachCombination(emptyList<List<Int>>()) { visited += it }
        assertEquals(listOf(emptyList()), visited)
    }
}
