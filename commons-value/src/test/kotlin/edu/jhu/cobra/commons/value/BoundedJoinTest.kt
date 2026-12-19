package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Tests for [BoundedJoin], one per distinct behavior of `docs/spec-bounded-join.md`.
 *
 * - `should keep at most K distinct exact members` — empty input, duplicates, exact union up to K without policy calls.
 * - `should select past K when distinct members exceed K` — retention, generalization, type normalization, single classification.
 * - `should preserve past K form and combine retained state on a past-K input` — past-K persistence, grouping and order.
 * - `should retain eligible members beside plain summary on an unknown input` — unknown input forces plain summary and skips summaryOf.
 * - `should select past K when forcePastK is true` — forced past-K transition within K and on empty input.
 * - `should combine summaries with absence as identity and plain summary as absorbing` — structured summary merge laws.
 * - `should reject a bound below one` — invalid K rejected at construction.
 */
internal class BoundedJoinTest {
    private val keptNames = setOf("keep_a", "keep_b", "keep_c")

    private fun member(name: String): BoundedJoinElement<String, String, String> = BoundedJoinElement.Members(setOf(name))

    private fun joiner(
        k: Int = 2,
        summaryOf: (String) -> String? = { null },
        combineSummary: (String, String) -> String = { left, right -> left.commonPrefixWith(right) },
        normalizeTypes: (Set<String>) -> Set<String> = { types ->
            if ("any" in types) setOf("any") else types
        },
    ): BoundedJoin<String, String, String> =
        BoundedJoin(
            k,
            BoundedJoinPolicy(
                keeps = { it in keptNames },
                typesOf = { if (it.startsWith("#")) setOf("num") else setOf("text") },
                plainSummary = "",
                generalize = { it.uppercase() },
                summaryOf = summaryOf,
                combineSummary = combineSummary,
                normalizeTypes = normalizeTypes,
            ),
        )

    @Test
    fun `should keep at most K distinct exact members`() {
        var policyCalls = 0
        val join =
            BoundedJoin(
                2,
                BoundedJoinPolicy<String, String, String>(
                    keeps = {
                        policyCalls++
                        false
                    },
                    typesOf = {
                        policyCalls++
                        setOf("text")
                    },
                    plainSummary = "",
                ),
            )
        assertEquals(BoundedJoinElement.Members(emptySet()), join.join(emptyList()))
        assertEquals(
            BoundedJoinElement.Members(setOf("a", "b")),
            join.join(listOf(member("a"), member("b"), member("a"))),
        )
        assertEquals(0, policyCalls)
    }

    @Test
    fun `should select past K when distinct members exceed K`() {
        var keepCalls = 0
        var typeCalls = 0
        var generalizeCalls = 0
        val join =
            BoundedJoin(
                2,
                BoundedJoinPolicy<String, String, String>(
                    keeps = {
                        keepCalls++
                        it in keptNames
                    },
                    typesOf = {
                        typeCalls++
                        if (it.startsWith("#")) setOf("any") else setOf("text")
                    },
                    plainSummary = "",
                    generalize = {
                        generalizeCalls++
                        it.uppercase()
                    },
                    normalizeTypes = { types -> if ("any" in types) setOf("any") else types },
                ),
            )
        val joined = join.join(listOf("x", "keep_a", "#1", "x", "keep_a").map(::member))
        assertEquals(BoundedJoinElement.PastK(setOf("KEEP_A"), setOf("any"), summary = ""), joined)
        assertEquals(3, keepCalls)
        assertEquals(3, typeCalls)
        assertEquals(1, generalizeCalls)

        val allKept = joiner(k = 2).join(listOf("keep_a", "keep_b", "keep_c").map(::member))
        assertEquals(
            BoundedJoinElement.PastK(setOf("KEEP_A", "KEEP_B", "KEEP_C"), setOf("text"), summary = null),
            allKept,
        )
    }

    @Test
    fun `should preserve past K form and combine retained state on a past-K input`() {
        val join = joiner(k = 2)
        val pastK = BoundedJoinElement.PastK(setOf("KEEP_A"), setOf("text"), summary = null)
        assertEquals(pastK, join.join(listOf(pastK)))
        val inputs = listOf(pastK, member("keep_b"), member("#1"), member("x"))
        val expected = BoundedJoinElement.PastK(setOf("KEEP_A", "KEEP_B"), setOf("text", "num"), summary = "")
        assertEquals(expected, join.join(inputs))
        val leftGrouped = inputs.reduce { acc, next -> join.join(listOf(acc, next)) }
        val rightGrouped = inputs.reduceRight { next, acc -> join.join(listOf(next, acc)) }
        assertEquals(expected, leftGrouped)
        assertEquals(expected, rightGrouped)
    }

    @Test
    fun `should retain eligible members beside plain summary on an unknown input`() {
        var summaryCalls = 0
        val join =
            joiner(
                k = 3,
                summaryOf = {
                    summaryCalls++
                    "pre_$it"
                },
            )
        val joined = join.join(listOf(BoundedJoinElement.Unknown(setOf("num")), member("keep_a"), member("other")))
        assertEquals(BoundedJoinElement.PastK(setOf("KEEP_A"), setOf("num", "text"), summary = ""), joined)
        assertEquals(0, summaryCalls)
    }

    @Test
    fun `should select past K when forcePastK is true`() {
        val join = joiner(k = 3)
        assertEquals(
            BoundedJoinElement.PastK<String, String, String>(emptySet(), emptySet(), summary = null),
            join.join(emptyList(), forcePastK = true),
        )
        assertEquals(
            BoundedJoinElement.PastK(setOf("KEEP_A"), setOf("text"), summary = null),
            join.join(listOf(member("keep_a")), forcePastK = true),
        )
    }

    @Test
    fun `should combine summaries with absence as identity and plain summary as absorbing`() {
        val summaries = mapOf("a" to "pre_long", "b" to "pre_short")
        val join = joiner(k = 2, summaryOf = summaries::get)
        val absent = BoundedJoinElement.PastK(setOf("KEEP_A"), setOf("text"), summary = null)
        val combined = join.join(listOf(absent, member("a"), member("b")))
        assertEquals(BoundedJoinElement.PastK(setOf("KEEP_A"), setOf("text"), summary = "pre_"), combined)
        assertEquals(combined, join.join(listOf(combined, absent)))
        val plain = join.join(listOf(combined, member("unstructured")))
        assertEquals(BoundedJoinElement.PastK(setOf("KEEP_A"), setOf("text"), summary = ""), plain)
        assertEquals(plain, join.join(listOf(plain, member("a"))))
    }

    @Test
    fun `should reject a bound below one`() {
        assertFailsWith<IllegalArgumentException> { joiner(k = 0) }
        assertFailsWith<IllegalArgumentException> { joiner(k = -1) }
    }
}
