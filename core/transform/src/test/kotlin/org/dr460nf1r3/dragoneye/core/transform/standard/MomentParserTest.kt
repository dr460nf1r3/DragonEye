package org.dr460nf1r3.dragoneye.core.transform.standard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId

class MomentParserTest {
    @Test
    fun `reads names of months, hours of half a day and literal text`() {
        assertEquals("2024-03-05T00:07Z[UTC]", "MMM D, YYYY [at] hh:mm a" reads "Mar 5, 2024 at 12:07 am")
        assertEquals("2024-03-05T12:07Z[UTC]", "MMMM DD YYYY h:mm A" reads "March 05 2024 12:07 PM")
    }

    @Test
    fun `a sign of a regular expression in the format is only itself`() {
        assertEquals("2024-03-05T00:00Z[UTC]", "YYYY.MM.DD" reads "2024.03.05")
        assertNull("YYYY.MM.DD" reads "2024-03-05")
        assertEquals("2024-03-05T00:00Z[UTC]", "{YYYY}|(MM)+DD]" reads "{2024}|(03)+05]")
    }

    private infix fun String.reads(text: String) = MomentParser(this).parse(text, ZoneId.of("UTC"))?.toString()
}
