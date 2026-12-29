package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.junit.Assert.assertEquals
import org.junit.Test

class NaturalOrderTest {
    @Test
    fun `a number in a text is compared as a number`() {
        assertEquals(listOf("sd2", "SD10", "sd10a"), listOf("sd10a", "SD10", "sd2").sortedWith(NATURAL_ORDER))
    }

    /** `Char.isDigit` accepts the digits of all scripts, but a text that starts with one is not always a number. */
    @Test
    fun `a digit of another script is a part of the text`() {
        val texts = listOf("\u0663 disks", "\u0662 disks", "1 disk")

        assertEquals(listOf("1 disk", "\u0662 disks", "\u0663 disks"), texts.sortedWith(NATURAL_ORDER))
    }
}
