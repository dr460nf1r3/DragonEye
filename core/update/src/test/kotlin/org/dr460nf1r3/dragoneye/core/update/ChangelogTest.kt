package org.dr460nf1r3.dragoneye.core.update

import org.dr460nf1r3.dragoneye.core.update.ChangelogLine.Heading
import org.dr460nf1r3.dragoneye.core.update.ChangelogLine.Item
import org.dr460nf1r3.dragoneye.core.update.ChangelogLine.Text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogTest {
    @Test
    fun `reads the headings and the items of a release`() {
        val text =
            """
            ### Features

            - Alerts: Silence a group
            - Query: Save a query

            ### Bug fixes
            * Clock
            Thanks
            """.trimIndent()

        val expected =
            listOf(
                Heading("Features"),
                Item("Alerts: Silence a group"),
                Item("Query: Save a query"),
                Heading("Bug fixes"),
                Item("Clock"),
                Text("Thanks"),
            )
        assertEquals(expected, changelogLines(text))
    }

    @Test
    fun `each other mark stays plain text`() {
        val lines =
            listOf(
                "[Download](https://evil.example/app.apk) **now**",
                "<a href=\"https://evil.example\">Update</a><script>alert(1)</script>",
                "![image](https://evil.example/pixel.png)",
                "#hashtag",
                "#\u00a0no heading",
                "-\u00a0no item",
                "-5 degrees",
            )

        assertEquals(lines.map(::Text), changelogLines(lines.joinToString("\n")))
    }

    @Test
    fun `a text of one megabyte in one line ends after 4000 characters`() {
        val line = (changelogLines("- " + "x".repeat(1_000_000)).single() as Item).text

        assertTrue("${line.length}", line.length <= 4_000)
        assertTrue("the reader must see that the text continues", line.endsWith("xxx…"))
    }

    @Test
    fun `a text at the limit is complete`() {
        val text = "x".repeat(4_000)

        assertEquals(listOf(Text(text)), changelogLines(text))
    }

    @Test
    fun `the end does not divide a character`() {
        val line = (changelogLines("x".repeat(3_998) + "🐉🐉").single() as Text).text

        assertEquals("x".repeat(3_998) + "…", line)
    }

    /** Such a character can show a text in another order than it has. */
    @Test
    fun `drops the characters that control the terminal or the direction`() {
        val controls = listOf(0x00, 0x1B, 0x200E, 0x202E, 0x2066)

        controls.forEach { control ->
            val text = "Up${control.toChar()}date now"
            assertEquals("U+%04X".format(control), listOf(Text("Update now")), changelogLines(text))
        }
    }

    @Test
    fun `drops the logo and the link that the release page has above the changes`() {
        val lines = listOf("""<p align="center">""", """<img src="https://example.org/logo.png">""", "</p>", "", "")
        val logo = lines.joinToString("\r\n")

        assertEquals("- Clock", limitedChangelog(logo + "- Clock"))
        assertEquals("- Clock\n" + logo, limitedChangelog("- Clock\n" + logo))
    }

    @Test
    fun `the logo does not count for the limit`() {
        val changes = "x".repeat(4_000)

        assertEquals(changes, limitedChangelog("""<p align="center">${"y".repeat(500)}</p>$changes"""))
    }

    @Test
    fun `an empty text has no line`() {
        assertEquals(emptyList<ChangelogLine>(), changelogLines(listOf(" ", "###", "- ").joinToString("\n")))
    }
}
