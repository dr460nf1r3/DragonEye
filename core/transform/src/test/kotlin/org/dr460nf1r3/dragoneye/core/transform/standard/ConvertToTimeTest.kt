package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Texts and numbers that become times. Ported from
 * packages/grafana-data/src/transformations/transformers/convertFieldType.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class ConvertToTimeTest {
    @Test
    fun `reads a time in the zone of the device`() {
        assertEquals(
            times("v", 1_626_674_400_000, 1_627_020_000_000, 1_626_674_400_250, 1_626_674_400_000),
            texts(
                "v",
                "2021-07-19 00:00:00.000",
                "2021-07-23 00:00:00",
                "2021-07-19 00:00:00.25",
                "2021-07-19",
            ).toTime(),
        )
    }

    @Test
    fun `the format decides which part of a time counts`() {
        val dates = texts("v", "2017-07-19 00:00:00.000", "2021-08-02 00:00:00.000")

        assertEquals(times("v", 1_483_246_800_000, 1_609_477_200_000), dates.toTime(format = "YYYY"))
    }

    @Test
    fun `reads a time in the zone of the options`() {
        val date = texts("v", "2024-01-01 00:00:00")
        val midnight = 1_704_067_200_000

        assertEquals(times("v", midnight), date.toTime(format = "YYYY-MM-DD HH:mm:ss", zone = "utc"))
        assertEquals(
            times("v", midnight - 19_800_000),
            date.toTime(format = "YYYY-MM-DD HH:mm:ss", zone = "Asia/Kolkata"),
        )
        assertEquals(times("v", midnight), date.toTime(format = "", zone = "utc"))
    }

    @Test
    fun `a text that is not a time has no value`() {
        val broken = texts("v", "2021/08-01 00:00.00:000", "2021/08/01 00.00-000", "unknown", "", null, "2021-02-30")

        assertEquals(times("v", null, null, null, null, null, null), broken.toTime())
    }

    @Test
    fun `reads ISO 8601 with each offset`() {
        val texts =
            mapOf(
                "2021-11-11T19:45:00Z" to 1_636_659_900_000,
                "2021-11-11T19:45:00+05:30" to 1_636_640_100_000,
                "2021-11-11T19:45:00-05:30" to 1_636_679_700_000,
                "2021-11-11T19:45:00+0530" to 1_636_640_100_000,
                "2021-11-11T19:45:00-0530" to 1_636_679_700_000,
                "2021-11-11T19:45:00.0000000000+05:30" to 1_636_640_100_000,
                "2021-11-11T19:45:00.0000000000-0530" to 1_636_679_700_000,
                "2021-11-11T19:45:00.000Z" to 1_636_659_900_000,
                "2021-11-11T19:45:00.0000000000Z" to 1_636_659_900_000,
            )

        assertEquals(
            times("v", *texts.values.toTypedArray()),
            texts("v", *texts.keys.toTypedArray()).toTime(),
        )
    }

    @Test
    fun `reads the other forms of a date`() {
        val midnight = 1_704_067_200_000
        val formats =
            listOf(
                "20240101" to "YYYYMMDD",
                "1.1.2024 00:00" to "D.M.YYYY HH:mm",
                "1st January 2024" to "Do MMMM YYYY",
                "Jan 1, 2024 12:00 AM" to "MMM D, YYYY h:mm A",
                "Mon 01/01/24" to "ddd DD/MM/YY",
                "2024-001" to "YYYY-DDDD",
                "2024-01-01T02:00:00+02:00" to "YYYY-MM-DDTHH:mm:ssZ",
                "at 2024/01/01" to "[at] YYYY/MM/DD",
                "2024/01/01 00:00:00" to "",
                "01/01/2024" to "",
                "Mon, 01 Jan 2024 00:00:00 GMT" to "",
                "1704067200000" to "",
            )

        formats.forEach { (text, format) ->
            assertEquals(text, times("v", midnight), texts("v", text).toTime(format, zone = "utc"))
        }
        assertEquals(times("v", null), texts("v", "31.02.2024").toTime(format = "DD.MM.YYYY"))
        assertEquals(times("v", null), texts("v", "12:00").toTime(format = "HH:mm"))
    }

    @Test
    fun `a number is already a time`() {
        val times = times("v", 1_728_397_800_000, 1_728_397_815_000)
        val numbers = numbers("v", 1_728_397_800_000, 1_728_397_815_000)

        assertEquals(times, numbers.toTime())
        assertEquals(times, numbers.toTime(format = "x"))
        assertEquals(times, texts("v", "1728397800000", "1728397815000").toTime(format = "x"))
        assertEquals(times, times.toTime(format = "X"))
        assertEquals(times("v", null, 5000, null), numbers("v", null, 5000, 0).toTime())
    }

    @Test
    fun `the format of Unix has seconds`() {
        val times = times("v", 1_728_397_800_000, 1_728_397_815_000)

        assertEquals(times, numbers("v", 1_728_397_800, 1_728_397_815).toTime(format = "X"))
        assertEquals(times, texts("v", "1728397800", "1728397815").toTime(format = "X"))
        assertEquals(times("v", null, null), flags("v", listOf(true, null)).toTime())
    }

    private fun Field.toTime(
        format: String? = null,
        zone: String = "",
    ): Field {
        val dateFormat = format?.let { """"dateFormat": "$it", """ }.orEmpty()
        return convertedTo("time", more = """$dateFormat"timezone": "$zone"""", zones = EASTER)
    }
}
