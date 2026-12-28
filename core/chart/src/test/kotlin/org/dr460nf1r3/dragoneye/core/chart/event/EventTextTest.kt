package org.dr460nf1r3.dragoneye.core.chart.event

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EventTextTest {
    @Test
    fun `a text without HTML stays as it is`() {
        assertEquals("load < 5 && load > 3\nsecond", plain(" load < 5 && load > 3\nsecond\n"))
    }

    @Test
    fun `the tags of HTML disappear and the lines stay`() {
        assertEquals(
            "Maintenance of node\nuntil 5 & later",
            plain("<b>Maintenance</b> of <i>node</i>\nuntil 5 &amp; later"),
        )
    }

    @Test
    fun `what only looks like a tag stays, also between real ones`() {
        assertEquals("load <b and c> 5", plain("load <b and c> 5"))
        assertEquals("use <host>:<port>", plain("use <host>:<port>"))
        assertEquals("load <b and c> of <host> is 5 < 6", plain("<i>load</i> <b and c> of <host> is 5 < 6"))
    }

    @Test
    fun `a link shows the address that it opens`() {
        assertEquals(
            "See https://good.test (https://evil.test/a) and https://same.test",
            plain(
                """See <a href="https://evil.test/a">https://good.test</a> and """ +
                    """<a href="https://same.test">https://same.test</a>""",
            ),
        )
    }

    @Test
    fun `a script is not text`() {
        assertEquals("before after", plain("before <script>alert(1)</script>after"))
    }

    @Test
    fun `a text cannot change the direction, also not with an entity`() {
        assertEquals("safe gpj.exe", plain("safe \u202Egpj.exe"))
        assertEquals("safe gpj.exe", plain("<b>safe</b> &#8238;gpj.exe"))
    }

    @Test
    fun `a text has a limit before the parser reads it`() {
        assertEquals(EVENT_TEXT_LIMIT, plain("a".repeat(100_000)).length)
        assertEquals(EVENT_TEXT_LIMIT - 3, plain("<b>" + "a".repeat(100_000)).length)
    }

    private fun plain(text: String) = annotation(0, text = text).plainText
}
