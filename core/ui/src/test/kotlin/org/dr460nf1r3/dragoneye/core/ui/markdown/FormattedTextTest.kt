package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LONG = 200_000
private const val LONGEST_SHOWN = 60_000

class FormattedTextTest {
    private val answer =
        """
        ## Cause of `up == 0`

        The disk of **web-1** is full, see [the runbook](https://example.org/disk) and *x*.

        - first
          - inner **bold**
        1. one

        ```promql
        rate(x[5m]) * 2
        ```

        | Name | Value |
        | --- | ---: |
        | a \| b | `1` |

        Done.
        """.trimIndent()

    private val FormattedText.paragraphs
        get() = parts.filterIsInstance<TextPart.Paragraph>().map { it.text.text }

    @Test
    fun `reads each kind of block`() {
        val parts = formattedText(answer).parts

        assertEquals("Cause of up == 0", (parts[0] as TextPart.Heading).text.text)
        assertEquals("The disk of web-1 is full, see the runbook and x.", (parts[1] as TextPart.Paragraph).text.text)
        assertEquals(
            listOf(Triple("first", 0, null), Triple("inner bold", 1, null), Triple("one", 0, "1")),
            (parts[2] as TextPart.Listing).items.map { Triple(it.text.text, it.depth, it.number) },
        )
        assertEquals(
            TextPart.Code(CodeText(text = "rate(x[5m]) * 2", language = "promql"), isComplete = true),
            parts[3],
        )
        val table = parts[4] as TextPart.Table
        assertEquals(listOf("Name", "Value"), table.header.map(AnnotatedString::text))
        assertEquals(listOf(listOf("a | b", "1")), table.rows.map { row -> row.map(AnnotatedString::text) })
    }

    @Test
    fun `bold text and code have their look`() {
        val text = markedText("a **b `c`** `**d**`")

        assertEquals("a b c **d**", text.text)
        assertEquals(listOf(2 to 5), text.placesOf { it.fontWeight == FontWeight.Bold })
        assertEquals(listOf(4 to 5, 6 to 11), text.placesOf { it.fontFamily == FontFamily.Monospace })
    }

    /** An address of an image with the data of a log line in it must never load, and it is no link either. */
    @Test
    fun `an image and HTML are only text`() {
        val source = """![x](https://a.example/?q=1) <img src="https://a.example"> <a href="//a.example">a</a>"""
        val text = (formattedText(source).parts.single() as TextPart.Paragraph).text

        assertEquals(source, text.text)
        assertFalse(text.hasLinkAnnotations(start = 0, end = text.length))
    }

    @Test
    fun `a sign that turns the text is visible`() {
        assertEquals(listOf("a\\u202Eb"), formattedText("a\u202Eb").paragraphs)
    }

    @Test
    fun `a very long text does not stop the app`() {
        val text = formattedText("a".repeat(LONG)).paragraphs.single()

        assertTrue(text.length <= LONGEST_SHOWN)
    }

    /** Each cell and each item is a text of its own in one layout on the main thread. */
    @Test
    fun `the tables and the lists of one text together have a limit`() {
        val wide = "a|".repeat(20) + "\n" + "-|".repeat(20) + "\n" + "1|".repeat(20)
        val tables = listOf("a|b\n-|-\n" + "1|2\n".repeat(1_500), "$wide\n\n".repeat(300), "|".repeat(20_000) + "\n|-|")
        val lists = listOf("- a\n".repeat(LONG), "- a\n\n".repeat(900))

        val cells = tables.map { text -> formattedText(text).parts.sumOf(::cellsOf) }
        val items = lists.map { text -> formattedText(text).parts.sumOf(::itemsOf) }

        assertEquals(listOf(600, 600, 20), cells)
        assertEquals(listOf(300, 300), items)
    }

    /** What the user saw must stay, also its kind. A row can get cells and a paragraph can get words. */
    @Test
    fun `each new piece only adds to the visible text`() {
        var before = formattedText("", isOpen = true).parts
        answer.indices.forEach { end ->
            val now = formattedText(answer.take(end + 1), isOpen = true).parts
            val piece = answer.take(end + 1).takeLast(20)
            assertTrue("A part went away after: $piece", now.size >= before.size)
            before.zip(now).forEach { (old, new) ->
                assertEquals("A part changed its kind after: $piece", old::class, new::class)
            }
            before.dropLast(1).zip(now).forEach { (old, new) ->
                assertEquals("A finished part changed after: $piece", old, new)
            }
            before = now
        }
    }

    @Test
    fun `no mark is visible before its end arrives`() {
        val cases =
            mapOf(
                "a **bo" to "a bo",
                "a **bold*" to "a bold",
                "a `co" to "a co",
                "a *it" to "a it",
                "see [the run" to "see",
                "see [the runbook](https://exam" to "see",
                "text\n| a | b |" to "text",
                "text\n| a | b |\n| -" to "text",
                "text\n-" to "text",
                "text\n``" to "text",
            )
        cases.forEach { (source, shown) ->
            assertEquals(source, listOf(shown), formattedText(source, isOpen = true).paragraphs.map(String::trim))
        }
        val code = formattedText("```promql\nup\n``", isOpen = true).parts.single()
        assertEquals(TextPart.Code(CodeText(text = "up", language = "promql"), isComplete = false), code)
    }

    private fun cellsOf(part: TextPart) = if (part is TextPart.Table) part.header.size * (part.rows.size + 1) else 0

    private fun itemsOf(part: TextPart) = if (part is TextPart.Listing) part.items.size else 0

    private fun AnnotatedString.placesOf(isWanted: (SpanStyle) -> Boolean) =
        spanStyles.filter { isWanted(it.item) }.map { it.start to it.end }
}
