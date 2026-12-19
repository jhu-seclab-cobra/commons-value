package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests for [firstDifference], one per distinct behavior of the spec in `docs/spec-ordered-comparison.md`.
 *
 * - `should return the first nonzero difference and stop` — stops at the first nonzero order
 * - `should return a non-returning element when no earlier element was unknown` — stops at `!canReturn`
 * - `should keep the result unknown when an unknown precedes a difference or non-returning element` — unknown masks later stops
 * - `should accumulate mayRaise across compared elements` — `mayRaise` combines with OR through the stopping element
 * - `should return equal when every element is equal or the sequence is empty` — all-equal, empty and trailing-unknown cases
 */
internal class OrderedComparisonTest {
    private data class Outcome(
        override val order: Int?,
        override val canReturn: Boolean = true,
        override val mayRaise: Boolean = false,
    ) : OrderedComparison

    @Test
    fun `should return the first nonzero difference and stop`() {
        val compared = ArrayList<String>()
        val table = mapOf("a" to Outcome(0), "b" to Outcome(-1), "c" to Outcome(1))
        val actual =
            firstDifference(listOf("a", "b", "c"), ::Outcome) { key ->
                compared += key
                table.getValue(key)
            }
        assertEquals(Outcome(order = -1, canReturn = true, mayRaise = false), actual)
        assertEquals(listOf("a", "b"), compared)
    }

    @Test
    fun `should return a non-returning element when no earlier element was unknown`() {
        val compared = ArrayList<String>()
        val table =
            mapOf(
                "a" to Outcome(0),
                "b" to Outcome(order = null, canReturn = false, mayRaise = true),
                "c" to Outcome(1),
            )
        val actual =
            firstDifference(listOf("a", "b", "c"), ::Outcome) { key ->
                compared += key
                table.getValue(key)
            }
        assertEquals(Outcome(order = null, canReturn = false, mayRaise = true), actual)
        assertEquals(listOf("a", "b"), compared)
    }

    @Test
    fun `should keep the result unknown when an unknown precedes a difference or non-returning element`() {
        val visitedForDiff = ArrayList<String>()
        val diffTable = mapOf("a" to Outcome(null), "b" to Outcome(1), "c" to Outcome(-1))
        val diffOutcome =
            firstDifference(listOf("a", "b", "c"), ::Outcome) { key ->
                visitedForDiff += key
                diffTable.getValue(key)
            }
        assertEquals(Outcome(order = null, canReturn = true, mayRaise = false), diffOutcome)
        assertEquals(listOf("a", "b"), visitedForDiff)

        val visitedForRaise = ArrayList<String>()
        val raiseTable =
            mapOf(
                "a" to Outcome(null),
                "b" to Outcome(order = null, canReturn = false, mayRaise = true),
                "c" to Outcome(1),
            )
        val raiseOutcome =
            firstDifference(listOf("a", "b", "c"), ::Outcome) { key ->
                visitedForRaise += key
                raiseTable.getValue(key)
            }
        assertEquals(Outcome(order = null, canReturn = true, mayRaise = true), raiseOutcome)
        assertEquals(listOf("a", "b"), visitedForRaise)
    }

    @Test
    fun `should accumulate mayRaise across compared elements`() {
        val beforeDiff =
            firstDifference(
                listOf(Outcome(0, mayRaise = true), Outcome(-1, mayRaise = false)),
                ::Outcome,
            ) { it }
        assertEquals(Outcome(order = -1, canReturn = true, mayRaise = true), beforeDiff)

        val acrossEqual =
            firstDifference(
                listOf(Outcome(0, mayRaise = true), Outcome(0, mayRaise = false)),
                ::Outcome,
            ) { it }
        assertEquals(Outcome(order = 0, canReturn = true, mayRaise = true), acrossEqual)
    }

    @Test
    fun `should return equal when every element is equal or the sequence is empty`() {
        assertEquals(
            Outcome(order = 0, canReturn = true, mayRaise = false),
            firstDifference(listOf(Outcome(0), Outcome(0)), ::Outcome) { it },
        )
        assertEquals(
            Outcome(order = 0, canReturn = true, mayRaise = false),
            firstDifference(emptyList<Outcome>(), ::Outcome) { it },
        )
        assertEquals(
            Outcome(order = null, canReturn = true, mayRaise = false),
            firstDifference(listOf(Outcome(0), Outcome(null), Outcome(0)), ::Outcome) { it },
        )
    }
}
