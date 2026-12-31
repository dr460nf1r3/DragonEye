package org.dr460nf1r3.dragoneye.core.chart.format

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTest {
    @Test
    fun `has headings, paragraphs and lists`() {
        assertEquals(
            "<h1>Web</h1><p>Two lines<br>of text</p><ul><li>one</li><li>two</li></ul><p>1. first</p><p>2. second</p>",
            markdownToHtml(
                """
                # Web #

                Two lines
                of text

                - one
                * two

                1. first
                2. second
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun `has emphasis, code and links`() {
        assertEquals(
            """<p><b>bold</b>, <i>italic</i>, <tt>a*b*</tt>, <a href="https://example.org/a_b_c">link</a></p>""",
            markdownToHtml("**bold**, _italic_, `a*b*`, [link](https://example.org/a_b_c)"),
        )
    }

    @Test
    fun `names with underscores stay as they are`() {
        assertEquals("<p>node_cpu_seconds_total 2 * 3 * 4</p>", markdownToHtml("node_cpu_seconds_total 2 * 3 * 4"))
    }

    @Test
    fun `a mark after a letter of any language is a part of the name`() {
        val text = "café_au_ и__b__ \u0663_c_"

        assertEquals("<p>$text</p>", markdownToHtml(text))
    }

    @Test
    fun `only a normal space makes a block`() {
        assertEquals("<p>#\u00a0a<br>-\u00a0b</p>", markdownToHtml("#\u00a0a\n-\u00a0b"))
    }

    @Test
    fun `a code block keeps its characters and lines`() {
        assertEquals(
            "<p><tt>rate(x[5m]) &lt; 1<br>&nbsp;&nbsp;# no heading</tt></p>",
            markdownToHtml(
                """
                ```promql
                rate(x[5m]) < 1
                  # no heading
                ```
                """.trimIndent(),
            ),
        )
    }

    /** The dashboard engine writes the signs of a value like this, so they are no Markdown. */
    @Test
    fun `the number of a sign shows the sign, also in code and in an address`() {
        assertEquals(
            """<p>&#42;a&#42; <tt>a&#95;b &amp;lt;</tt> <a href="https://a.example/&#41;&amp;b">x</a></p>""",
            markdownToHtml("&#42;a&#42; `a&#95;b &lt;` [x](https://a.example/&#41;&b)"),
        )
    }

    @Test
    fun `an open code block goes to the end`() {
        assertEquals("<p><tt>a</tt></p>", markdownToHtml("```\na"))
    }

    @Test
    fun `keeps the HTML of the dashboard`() {
        assertEquals("<p>a <b>b</b></p>", markdownToHtml("a <b>b</b>"))
    }

    @Test
    fun `a table stays as its source text`() {
        assertEquals("<p>| a | b |<br>| - | - |<br>| 1 | 2 |</p>", markdownToHtml("| a | b |\n| - | - |\n| 1 | 2 |"))
    }

    @Test
    fun `an empty text has no paragraph`() {
        assertEquals("", markdownToHtml(" \n\n"))
    }

    @Test
    fun `each mark of a single character ends at its own end`() {
        assertEquals(
            "<p><b>1</b> and <b>2</b>, <i>a</i> or <i>b</i></p>",
            markdownToHtml("**1** and **2**, *a* or *b*"),
        )
    }

    /** The text comes from a dashboard, and the panel reads it on the main thread. */
    @Test(timeout = 5_000)
    fun `a long line without the end of its marks does not stop the app`() {
        listOf("[", "[a](", " __a", "*a ").map { it.repeat(60_000 / it.length) }.forEach { line ->
            assertEquals("<p>${line.trim()}</p>", markdownToHtml(line))
        }
    }
}
