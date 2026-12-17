/*
 * Persistent list of trees.
 * - `should retain earlier typed trees through both prepend cases` — complete-tree weights and shared entries.
 * - `should prepend to decoded roots without changing prior versions` — typed prepend and independent reads.
 * - `should encode only the new entry and capture in preorder` — encoded sharing, order and callback counts.
 * - `should check named fields before narrowing` — checked views, text, integers and key diagnostics.
 * - `should reject malformed links and trees` — sizes, types, weights, order and incomplete children.
 * - `should check only leading links before encoding` — bounded reads and overflow before entry conversion.
 */
package edu.jhu.cobra.commons.value

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

internal class StoredTreesTest {
    private val records = StoredTrees("items")

    @Test
    fun `should retain earlier typed trees through both prepend cases`() {
        val format = StoredTreeFormat<String>()
        val a = prependStoredTree(null, "a", format)
        val b = prependStoredTree(a, "b", format)
        val c = prependStoredTree(b, "c", format)
        val d = prependStoredTree(c, "d", format)

        assertEquals(listOf(listOf(1), listOf(1, 1), listOf(3), listOf(1, 3)),
            listOf(a, b, c, d).map { root -> generateSequence(root) { it.rest }.map { it.weight }.toList() })
        assertEquals(listOf("d", "c", "b", "a"), d.newestFirst())
        assertEquals(listOf("c", "b", "a"), c.newestFirst())
        assertSame(a, b.rest)
        assertSame(b.tree, c.tree.left)
        assertSame(a.tree, c.tree.right)
        assertSame(c, d.rest)

        for (size in listOf(1, 2, 31, 32, 1023, 1024)) {
            val before = (1..size).fold(null as StoredTreeLink<String>?) { root, index ->
                prependStoredTree(root, "$index", format)
            }
            var fields = 0
            val measured = object : TreeFormat<StoredTreeLink<String>, StoredTree<String>, String> by format {
                override fun head(
                    list: StoredTreeLink<String>?,
                ): TreeHead<StoredTreeLink<String>, StoredTree<String>>? =
                    format.head(list)?.also { fields += 3 }
            }
            val after = prependStoredTree(before, "new", measured)
            val first = checkNotNull(before)
            val second = first.rest
            assertTrue(fields <= 6)
            if (second != null && first.weight == second.weight) {
                assertSame(first.tree, after.tree.left)
                assertSame(second.tree, after.tree.right)
                assertSame(second.rest, after.rest)
            } else {
                assertSame(first, after.rest)
            }
        }
    }

    @Test
    fun `should prepend to decoded roots without changing prior versions`() {
        val empty = records.decode<String>(ListVal()) { error("Unexpected entry") }
        assertEquals(emptyList<String>(), empty.newestFirst())
        val first = empty.prepend("a")
        assertNull(empty)
        val second = first.prepend("b")
        val joined = second.prepend("c")
        assertSame(first, second.rest)
        assertSame(second.tree, joined.tree.left)
        assertSame(first.tree, joined.tree.right)
        assertNull(joined.rest)
        joined.newestFirst().clear()
        assertEquals(listOf("c", "b", "a"), joined.newestFirst())
        assertEquals(listOf("b", "a"), second.newestFirst())
    }

    @Test
    fun `should encode only the new entry and capture in preorder`() {
        val encoded = mutableListOf<Int>()
        fun encode(entry: Int): IValue = entry.also(encoded::add).intVal
        val one = records.encode(null, 1, ::encode)
        val two = records.encode(one, 2, ::encode)
        val three = records.encode(two, 3, ::encode)
        assertSame(one, two[2])
        val branch = records.asList(three[1], "branch", size = 3)
        assertSame(two[1], branch[1])
        assertSame(one[1], branch[2])
        assertSame(one[2], three[2])
        val all = (4..10).fold(three) { root, entry -> records.encode(root, entry, ::encode) }
        assertEquals((1..10).toList(), encoded)
        val captured = mutableListOf<Int>()
        val root = records.decode(all) { records.asInt(it, "entry").also(captured::add) }
        assertEquals((10 downTo 1).toList(), captured)
        assertEquals(captured, root.newestFirst())
        assertEquals(listOf(11) + captured, root.prepend(11).newestFirst())
    }

    @Test
    fun `should check named fields before narrowing`() {
        val fields = ListVal("name".strVal, 0.intVal, Int.MAX_VALUE.intVal)
        assertSame(fields.core, records.asList(fields, "item"))
        assertEquals("name", records.text(fields[0], "name"))
        assertEquals(0, records.asInt(fields[1], "count"))
        assertEquals(Int.MAX_VALUE, records.asInt(fields[2], "count"))
        for (bad in listOf((-1).intVal, (Int.MAX_VALUE + 1L).intVal, NullVal)) {
            val failure = assertFailsWith<IllegalStateException> { records.asInt(bad, "count") }
            assertContains(failure.message.orEmpty(), "Malformed items: count")
        }
        assertFailsWith<IllegalStateException> { records.text(NullVal, "name") }
        assertFailsWith<IllegalStateException> { records.asList(NullVal, "item") }
        for (size in listOf(2, 4)) {
            assertFailsWith<IllegalStateException> { records.asList(fields, "item", size) }
        }
        assertEquals("Malformed items: duplicate", records.malformed("duplicate"))
    }

    @Test
    fun `should reject malformed links and trees`() {
        val leaf = ListVal("a".strVal)
        val branch = ListVal("b".strVal, leaf, leaf)
        val single = ListVal(1.intVal, leaf, ListVal())
        val pair = ListVal(1.intVal, leaf, single)
        val larger = ListVal(3.intVal, branch, ListVal())
        val invalid = listOf(
            ListVal(1.intVal, leaf),
            ListVal(1.intVal, leaf, ListVal(), NullVal),
            ListVal(1.intVal, leaf, NullVal),
            ListVal(0.intVal, leaf, ListVal()),
            ListVal(2.intVal, leaf, ListVal()),
            ListVal(1.intVal, branch, ListVal()),
            ListVal(3.intVal, leaf, ListVal()),
            ListVal(3.intVal, ListVal("b".strVal, leaf, NullVal), ListVal()),
            ListVal(3.intVal, branch, single),
            ListVal(1.intVal, leaf, pair),
            ListVal(1.intVal, leaf, ListVal(3.intVal, branch, larger)),
        )
        for (value in invalid) {
            val failure = assertFailsWith<IllegalStateException> { records.decode(value) { it } }
            assertContains(failure.message.orEmpty(), "Malformed items")
        }
    }

    @Test
    fun `should check only leading links before encoding`() {
        val invalidTail = ListVal(2.intVal, ListVal(), ListVal())
        val second = ListVal(3.intVal, ListVal(), invalidTail)
        val first = ListVal(1.intVal, ListVal(), second)
        assertSame(first, records.encode(first, "a") { it.strVal }[2])
        val largest = ListVal(Int.MAX_VALUE.intVal, ListVal(), ListVal())
        val overflow = ListVal(Int.MAX_VALUE.intVal, ListVal(), largest)
        for (bad in listOf(invalidTail, second, overflow)) {
            assertFailsWith<IllegalStateException> {
                records.encode(bad, "a") { throw AssertionError("Encoded before checking weights") }
            }
        }
    }
}
