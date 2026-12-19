package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests for [splitTextRuns] in `SplitRuns.kt`, one per distinct behavior of `docs/spec-split-runs.md`.
 *
 * - `should return one assembled part for empty input or input without matches` — empty list and unsplit items
 * - `should keep opaque items whole and call textOf once per item` — opaque retention and single inspection
 * - `should call textItem for every piece including first and empty pieces without merging` — per-piece construction
 * - `should preserve empty boundary pieces and distinguish run versus single separator regex` — boundary and regex splits
 * - `should keep opaque neighbors on their respective sides across splits` — neighbor placement across parts
 * - `should assemble each part once in order after scanning without mutating input` — scan-then-assemble order
 */
internal class SplitTextRunsTest {
    @Test
    fun `should return one assembled part for empty input or input without matches`() {
        assertEquals(
            listOf(emptyList<String?>()),
            splitTextRuns(emptyList<String?>(), { it }, { it }, "/".toRegex()) { it },
        )
        assertEquals(
            listOf(listOf<String?>(null, "abc", null)),
            splitTextRuns(listOf<String?>(null, "abc", null), { it }, { it }, "/".toRegex()) { it },
        )
    }

    @Test
    fun `should keep opaque items whole and call textOf once per item`() {
        var textCalls = 0
        val items = listOf<String?>(null, "a/b", null)
        val result =
            splitTextRuns(
                items = items,
                textOf = { item ->
                    textCalls++
                    item
                },
                textItem = { it },
                separator = "/".toRegex(),
            ) { it }
        assertEquals(3, textCalls)
        assertEquals(listOf(listOf<String?>(null, "a"), listOf<String?>("b", null)), result)
    }

    @Test
    fun `should call textItem for every piece including first and empty pieces without merging`() {
        val constructed = mutableListOf<String>()
        val result =
            splitTextRuns(
                items = listOf("a", "b/c//d", ""),
                textOf = { it },
                textItem = { piece ->
                    constructed += piece
                    "[$piece]"
                },
                separator = "/".toRegex(),
            ) { it }
        assertEquals(listOf("a", "b", "c", "", "d", ""), constructed)
        assertEquals(listOf(listOf("[a]", "[b]"), listOf("[c]"), listOf("[]"), listOf("[d]", "[]")), result)
    }

    @Test
    fun `should preserve empty boundary pieces and distinguish run versus single separator regex`() {
        val runRegex = "[\\\\/]+".toRegex()
        val singleBackslash = Regex.escape("\\").toRegex()
        assertEquals(
            listOf(listOf(""), listOf("a"), listOf("")),
            splitTextRuns(listOf("/a/"), { it }, { it }, runRegex) { it },
        )
        assertEquals(
            listOf(listOf("a"), listOf("b")),
            splitTextRuns(listOf("a//b"), { it }, { it }, runRegex) { it },
        )
        assertEquals(
            listOf(listOf("a"), listOf(""), listOf("b")),
            splitTextRuns(listOf("a\\\\b"), { it }, { it }, singleBackslash) { it },
        )
    }

    @Test
    fun `should keep opaque neighbors on their respective sides across splits`() {
        val items = listOf<String?>("x", null, "a/b", null, "y")
        val result = splitTextRuns(items, { it }, { it }, "/".toRegex()) { it }
        assertEquals(
            listOf(listOf<String?>("x", null, "a"), listOf<String?>("b", null, "y")),
            result,
        )
    }

    @Test
    fun `should assemble each part once in order after scanning without mutating input`() {
        val events = mutableListOf<String>()
        val input = listOf<String?>("a/b", null)
        val result =
            splitTextRuns(
                items = input,
                textOf = { item ->
                    events += "scan:$item"
                    item
                },
                textItem = { it },
                separator = "/".toRegex(),
            ) { part ->
                events += "assemble:$part"
                part.joinToString(",")
            }
        assertEquals(listOf("a", "b,null"), result)
        assertEquals(listOf("scan:a/b", "scan:null", "assemble:[a]", "assemble:[b, null]"), events)
        assertEquals(listOf<String?>("a/b", null), input)
    }
}
