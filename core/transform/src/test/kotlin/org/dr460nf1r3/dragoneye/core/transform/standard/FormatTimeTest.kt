package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.UTC_ZONES
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Patterns and zones for the text of a time.
 * Ported from packages/grafana-data/src/transformations/transformers/formatTime.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class FormatTimeTest {
    private val time = times("time", 1_612_939_600_000, 1_689_192_000_000, 1_682_025_600_000, 1_690_328_089_000, null)
    private val frames = listOf(frameOf(time))

    @Test
    fun `writes a time with a format`() {
        val months = listOf("2021-02", "2023-07", "2023-04", "2023-07", "Invalid date")

        assertEquals(months, frames.textsAfter("YYYY-MM"))
        assertEquals(
            listOf(
                "2021-02 6:46:40 am",
                "2023-07 8:00:00 pm",
                "2023-04 9:20:00 pm",
                "2023-07 11:34:49 pm",
                "Invalid date",
            ),
            frames.textsAfter("YYYY-MM h:mm:ss a"),
        )
        val shown = listOf(frameOf(time.copy(name = "created").shownAs("time")))
        assertEquals(months, shown.textsAfter("YYYY-MM"))
    }

    @Test
    fun `knows the parts of a time that Grafana knows`() {
        val cases =
            mapOf(
                "[Q]Q YYYY" to "Q3 2023",
                "DDD DDDD" to "193 193",
                "Do dddd dd d" to "12th Wednesday We 3",
                "k kk" to "24 24",
                "S SS SSS SSSS" to "0 07 078 0780",
                "W E" to "28 3",
                "YYYY-MM-DDTHH:mm" to "2023-07-12T00:00",
                "LT" to "12:00 AM",
                "LLLL" to "Wednesday, July 12, 2023 12:00 AM",
                "l" to "7/12/2023",
                "z Z" to "UTC +00:00",
                "\\\\D" to "D",
                "" to "",
            )

        cases.forEach { (format, expected) ->
            assertEquals(format, listOf(expected), listOf(frameOf(times("time", MIDNIGHT))).textsAfter(format))
        }
    }

    @Test
    fun `uses the zone of the device unless the options name another one`() {
        val zones = Zones(panel = ZoneOffset.UTC, device = ZoneId.of("Asia/Tokyo"))
        val expected =
            mapOf(
                "utc" to "00:00",
                "" to "09:00",
                "browser" to "09:00",
                "Europe/Berlin" to "02:00",
                "Nowhere" to "09:00",
            )

        expected.forEach { (zone, text) ->
            val frames = listOf(frameOf(times("time", MIDNIGHT)))
            assertEquals(zone, listOf(text), frames.textsAfter("HH:mm", zone, zones))
        }
    }

    private fun List<Frame>.textsAfter(
        format: String,
        zone: String = "utc",
        zones: Zones = UTC_ZONES,
    ): List<String?> {
        val options = """{"timeField": "time", "outputFormat": "$format", "timezone": "$zone"}"""
        return (
            after("formatTime", options, zones)
                .single()
                .fields
                .single()
                .column as Column.Texts
        ).values
    }

    private companion object {
        const val MIDNIGHT = 1_689_120_000_078
    }
}
