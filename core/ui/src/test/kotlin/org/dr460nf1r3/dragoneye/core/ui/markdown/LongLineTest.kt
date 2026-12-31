package org.dr460nf1r3.dragoneye.core.ui.markdown

import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

private const val LONGEST = 60_000
private const val SECONDS = 5L

/** A model can write any line, and the chat shows no new state while the app reads one. */
class LongLineTest {
    // A usual line takes some milliseconds, also on a slow machine.
    @get:Rule
    val timeout: Timeout = Timeout.seconds(SECONDS)

    @Test
    fun `a heading with many spaces`() = assertRead("# a" + " ".repeat(LONGEST - 10) + "b")

    @Test
    fun `links without an end`() = assertRead("[".repeat(LONGEST), "[a](".repeat(LONGEST / 4))

    @Test
    fun `a line below the names of a table that starts with spaces`() =
        assertRead("a | b\n" + " ".repeat(LONGEST - 10) + "|")

    @Test
    fun `a line below the names of a table with many columns`() = assertRead("a | b\n" + "|-".repeat(LONGEST / 2 - 10))

    @Test
    fun `bold text without an end`() = assertRead("**a ".repeat(LONGEST / 4), " __a".repeat(LONGEST / 4))

    @Test
    fun `a line of underscores in a text`() = assertRead("a " + "_".repeat(LONGEST - 10))

    @Test
    fun `an open link at the end`() = assertRead("[a](".repeat(LONGEST / 4 - 2) + " b")

    private fun assertRead(vararg texts: String) =
        texts.forEach { text ->
            formattedText(text, isOpen = true)
            assertFalse(formattedText(text).isEmpty)
        }
}
