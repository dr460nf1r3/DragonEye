package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The date formats of the period.
 * Ported from public/app/features/templating/template_srv.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class DateFormatTest {
    private val range =
        TimeRange(start = Instant.ofEpochMilli(1_594_671_549_254), end = Instant.ofEpochMilli(1_595_237_229_747))

    @Test
    fun `writes the start of the period in the format of the text`() {
        val expected =
            mapOf(
                "\${__from}" to "1594671549254",
                "\${__from:date:seconds}" to "1594671549",
                "\${__from:date}" to "2020-07-13T20:19:09.254Z",
                "\${__from:date:iso}" to "2020-07-13T20:19:09.254Z",
                "\${__from:date:YYYY-MM}" to "2020-07",
            )

        assertEquals(expected, expected.mapValues { (text, _) -> replace(text, ZoneOffset.UTC) })
    }

    @Test
    fun `a format can have a colon and text in brackets`() {
        assertEquals("09:27 on Mon", replace("\${__to:date:HH:mm [on] ddd}", ZoneOffset.UTC))
    }

    @Test
    fun `a format uses the zone of the dashboard and the ISO date does not`() {
        val tokyo = ZoneId.of("Asia/Tokyo")

        assertEquals("2020-07-14 05:19", replace("\${__from:date:YYYY-MM-DD HH:mm}", tokyo))
        assertEquals("2020-07-13T20:19:09.254Z", replace("\${__from:date:iso}", tokyo))
    }

    private fun replace(
        text: String,
        zone: ZoneId,
    ): String = Interpolation(emptyList(), Globals.forDashboard(dashboard(), range, zone)).plain(text)
}
