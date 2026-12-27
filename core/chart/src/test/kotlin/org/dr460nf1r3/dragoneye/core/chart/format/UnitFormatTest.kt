package org.dr460nf1r3.dragoneye.core.chart.format

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

private const val JULY_2010 = 1.2780288e12

/**
 * The cases are ported from packages/grafana-data/src/valueFormats/valueFormats.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class UnitFormatTest {
    @Test
    fun `scales and rounds as Grafana does`() {
        assertFormats(
            Triple("currencyUSD", 2, 1532.82) to "\$1.53K",
            Triple("currencyKRW", 2, 1532.82) to "₩1.53K",
            Triple("none", null, 3.23) to "3.23",
            Triple("none", null, 0.0245) to "0.0245",
            Triple("none", null, 1 / 3.0) to "0.333",
            Triple("short", null, 1000.0) to "1 K",
            Triple("short", null, 1200.0) to "1.20 K",
            Triple("short", null, 1_500_000.0) to "1.50 Mil",
            Triple("short", null, 1_000_120.0) to "1.00 Mil",
            Triple("short", null, 98_765.0) to "98.8 K",
            Triple("kbytes", null, 10_000_000.0) to "9.54 GiB",
            Triple("deckbytes", null, 10_000_000.0) to "10 GB",
            Triple("megwatt", 3, 1000.0) to "1.000 GW",
            Triple("mohm", 3, 1000.0) to "1.000 Ω",
            Triple("dBm", 0, -60.0) to "-60 dBm",
            Triple("Mohm", 3, 1000.0) to "1.000 GΩ",
            Triple("µfarad", 3, 1000.0) to "1.000 mF",
            Triple("ffarad", 3, 1000.0) to "1.000 pF",
            Triple("bytes", null, 1_280_000_125.0) to "1.19 GiB",
            Triple("locale", null, 1_500_000.0) to "1,500,000",
            Triple("farenheit", null, 5.0) to "5 °F",
        )
    }

    @Test
    fun `durations change their unit`() {
        assertFormats(
            Triple("ms", 4, 0.0024) to "0.0024 ms",
            Triple("ms", 0, 100.0) to "100 ms",
            Triple("ms", 2, 1250.0) to "1.25 s",
            Triple("ms", 1, 10_000_086.123) to "2.8 hours",
            Triple("ms", 1, -10_000_086.123) to "-2.8 hours",
            Triple("ms", null, 1000.0) to "1 s",
            Triple("ms", 0, 1200.0) to "1 s",
            Triple("ns", null, 480_000_000_000.0) to "8 mins",
            Triple("ns", null, 60_000_000_000.0) to "1 min",
            Triple("ns", null, 864_000_000_000_000.0) to "10 days",
            Triple("s", null, 0.0) to "0 s",
            Triple("s", null, 0.25) to "250 ms",
            Triple("s", null, 90_061.0) to "1.04 days",
            Triple("m", null, 30.0) to "30 min",
            Triple("d", null, 730.0) to "2 years",
            Triple("timeticks", null, 200.0) to "2 s",
        )
    }

    @Test
    fun `a name with a colon describes its own unit`() {
        assertFormats(
            Triple("a", 0, 1532.82) to "1533 a",
            Triple("prefix:b", null, 1532.82) to "b1533",
            Triple("suffix:d", null, 1532.82) to "1533 d",
            Triple("si:µF", 2, 0.0) to "0.00 µF",
            Triple("si:µF", 2, 1234.0) to "1.23 mF",
            Triple("si:µF", 2, 1_234_000_000_000_000.0) to "1.23 GF",
            Triple("count:xpm", 2, 1_234_567.0) to "1.23M xpm",
            Triple("count:x/min", 2, 1234.0) to "1.23K x/min",
            Triple("currency:@", 2, 1234.0) to "@1.23K",
            Triple("currency:financial:\$", 2, 1_234_567.0) to "\$1,234,567.00",
            Triple("currency:financial:\$", null, 1_234_567.0) to "\$1,234,567",
            Triple("currency:financial:€:suffix", 2, 1234.56) to "1,234.56€",
            Triple("currency:financial:", 2, 5.0) to "5.00",
            Triple("bool:Open/Closed", null, 1.0) to "Open",
            Triple("bool:Open", null, 0.0) to "-",
        )
    }

    @Test
    fun `dates have the pattern of the unit`() {
        assertFormats(
            Triple("time:YYYY", 0, JULY_2010) to "2010",
            Triple("time:YYYY.MM", 0, JULY_2010) to "2010.07",
            Triple("time:[at] dddd, MMM Do H:mm A Z", 0, JULY_2010) to "at Friday, Jul 2nd 0:00 AM +00:00",
            Triple("dateTimeAsIso", 0, JULY_2010) to "2010-07-02 00:00:00",
            Triple("dateTimeAsUS", 0, JULY_2010) to "07/02/2010 12:00:00 am",
            Triple("dateTimeAsSystem", 0, JULY_2010) to "2010-07-02 00:00:00",
        )
    }

    @Test
    fun `dates of today are shorter`() {
        val evening = Instant.ofEpochMilli(JULY_2010.toLong()).plusSeconds(20 * 3600)
        val region = ENGLISH_UTC.copy(clock = Clock.fixed(evening, ZoneOffset.UTC))
        val texts =
            listOf("dateTimeAsIsoNoDateIfToday", "dateTimeAsUSNoDateIfToday", "dateTimeFromNow")
                .map { unitFormatOf(it, region).format(JULY_2010, null).asText() }

        assertEquals(listOf("00:00:00", "12:00:00 am", "20 hours ago"), texts)
        assertEquals("in a minute", relativeText(-60_000))
        assertEquals("a few seconds ago", relativeText(5_000))
        assertEquals("a day ago", relativeText(86_400_000))
        assertEquals("3 months ago", relativeText(90L * 86_400_000))
        assertEquals("2 years ago", relativeText(730L * 86_400_000))
    }

    @Test
    fun `plain numbers have other notations`() {
        assertFormats(
            Triple("ordinal", null, 1.0) to "1st",
            Triple("ordinal", null, 11.0) to "11th",
            Triple("ordinal", null, 22.0) to "22nd",
            Triple("ordinal", 2, 5.25) to "5th",
            Triple("ordinal", null, -3.0) to "-3rd",
            Triple("hex", null, 255.0) to "FF",
            Triple("hex0x", null, -10.0) to "-0xA",
            Triple("hex", 2, 10.5) to "A.8",
            Triple("sci", null, 123_456.0) to "1.23456e+5",
            Triple("sci", 1, 0.00012) to "1.2e-4",
            Triple("percentunit", null, 0.125) to "12.5%",
            Triple("bool", null, 0.0) to "False",
            Triple("bool_on_off", null, 2.0) to "On",
        )
    }

    @Test
    fun `numbers that are not finite have no unit`() {
        assertFormats(
            Triple("bytes", 2, Double.NaN) to "NaN",
            Triple("short", null, Double.POSITIVE_INFINITY) to "∞",
            Triple("reqps", null, Double.NEGATIVE_INFINITY) to "-∞ req/s",
        )
        listOf("dtdurations", "dthms", "clocks", "ordinal", "locale", "hex", "sci", "dateTimeAsIso").forEach { unit ->
            assertEquals(unit, "NaN", unitFormatOf(unit, ENGLISH_UTC).format(Double.NaN, null).asText())
        }
    }

    private fun assertFormats(vararg cases: Pair<Triple<String, Int?, Double>, String>) {
        val actual =
            cases.map { (case, _) ->
                val (unit, decimals, value) = case
                case to unitFormatOf(unit, ENGLISH_UTC).format(value, decimals).asText()
            }

        assertEquals(cases.toList(), actual)
    }
}
