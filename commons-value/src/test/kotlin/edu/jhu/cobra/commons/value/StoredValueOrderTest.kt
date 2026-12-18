/*
 * Structural order of absent values, integers, text and lists.
 * - `should order kinds absent, integer, text, list` -- kind rank, absence equal to absence.
 * - `should order integers by number` -- negative, zero and extreme numbers.
 * - `should order text by canonical text` -- lexicographic order.
 * - `should order lists by common prefix then size` -- first unequal element, nesting, prefix.
 * - `should reject a value of another kind` -- error type, message and the same-reference exception.
 */
package edu.jhu.cobra.commons.value

import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class StoredValueOrderTest {
    private fun order(
        left: IValue?,
        right: IValue?,
    ) = StoredValueOrder.compare(left, right).sign

    // A list holding one list; ListVal(inner) alone would read as a copy of inner.
    private fun nested(inner: ListVal) = ListVal(listOf<IValue>(inner))

    @Test
    fun `should order kinds absent, integer, text, list`() {
        val ascending = listOf(null, IntVal(Long.MAX_VALUE), StrVal(""), ListVal())

        for (low in ascending.indices) {
            for (high in ascending.indices) {
                assertEquals(low.compareTo(high), order(ascending[low], ascending[high]))
            }
        }
    }

    @Test
    fun `should order integers by number`() {
        assertEquals(-1, order(IntVal(Long.MIN_VALUE), IntVal(-1)))
        assertEquals(-1, order(IntVal(-1), IntVal(0)))
        assertEquals(1, order(IntVal(Long.MAX_VALUE), IntVal(0)))
        assertEquals(0, order(IntVal(7), IntVal(7)))
    }

    @Test
    fun `should order text by canonical text`() {
        assertEquals(-1, order(StrVal(""), StrVal("a")))
        assertEquals(-1, order(StrVal("ab"), StrVal("b")))
        assertEquals(1, order(StrVal("b"), StrVal("ab")))
        assertEquals(0, order(StrVal("a"), StrVal("a")))
    }

    @Test
    fun `should order lists by common prefix then size`() {
        assertEquals(-1, order(ListVal(IntVal(1), StrVal("z")), ListVal(IntVal(2))))
        assertEquals(-1, order(ListVal(IntVal(1)), ListVal(IntVal(1), IntVal(0))))
        assertEquals(1, order(nested(ListVal(IntVal(2))), nested(ListVal(IntVal(1), IntVal(9)))))
        assertEquals(-1, order(ListVal(StrVal("a")), nested(ListVal())))
        assertEquals(0, order(ListVal(IntVal(1), ListVal(StrVal("a"))), ListVal(IntVal(1), ListVal(StrVal("a")))))
    }

    @Test
    fun `should reject a value of another kind`() {
        val float = FloatVal(1.0)

        val error = assertFailsWith<IllegalStateException> { order(IntVal(1), float) }
        assertEquals("Unexpected stored value $float", error.message)
        assertFailsWith<IllegalStateException> { order(float, null) }
        assertFailsWith<IllegalStateException> { order(ListVal(float), ListVal(IntVal(1))) }
        assertEquals(0, order(float, float))
    }
}
