package org.dr460nf1r3.dragoneye.core.lezer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyntaxNodeTest {
    private val text = "f(1) # one\n+ ab"
    private val tree = sumsGrammar().parse(text)

    @Test
    fun `each node knows its part of the text`() {
        val parts = tree.preorder().map { it.name to it.textIn(text) }.toList()

        val expected =
            listOf(
                "Sums" to text,
                "Sum" to text,
                "Call" to "f(1)",
                "Identifier" to "f",
                "Number" to "1",
                "Comment" to "# one",
                "Plus" to "+",
                "Identifier" to "ab",
            )
        assertEquals(expected, parts)
    }

    @Test
    fun `gives the parts of a deep tree`() {
        val deep = sumsGrammar().parse("(".repeat(20_000) + "1" + ")".repeat(20_000))

        assertEquals(20_000, deep.preorder().count { it.name == "Group" })
    }

    @Test
    fun `finds the smallest node around a position`() {
        assertEquals("Comment", tree.deepestAt(6).name)
        assertEquals("Identifier", tree.deepestAt(14).name)
        assertEquals("Call", tree.deepestAt(1).name)
        assertEquals("Sum", tree.deepestAt(4).name)
    }

    @Test
    fun `finds a node by its name`() {
        val sum = tree.children.single()
        val call = sum.first("Call")

        assertEquals(sum, call?.parent("Sum"))
        assertNull(call?.parent("Sums"))
        assertEquals("ab", sum.child("Identifier")?.textIn(text))
        assertNull(sum.first("Identifier"))
    }

    @Test
    fun `an error is a node without a part of the text if something is missing`() {
        val error = sumsGrammar().parse("1+").preorder().single { it.isError }

        assertEquals(2 to 2, error.start to error.end)
    }
}
