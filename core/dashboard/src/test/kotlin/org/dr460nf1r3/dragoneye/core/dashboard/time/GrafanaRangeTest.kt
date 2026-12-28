package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Shows that intervals and relative times are the same as in Grafana.
 * Ported from packages/grafana-data/src/datetime/rangeutil.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class GrafanaRangeTest {
    @Test
    fun `rounds an interval`() {
        val expected =
            mapOf(
                9L to 1L,
                34L to 20L,
                74L to 50L,
                149L to 100L,
                349L to 200L,
                749L to 500L,
                1_499L to 1_000L,
                3_499L to 2_000L,
                7_499L to 5_000L,
                12_499L to 10_000L,
                17_499L to 15_000L,
                24_999L to 20_000L,
                44_999L to 30_000L,
                89_999L to 60_000L,
                209_999L to 120_000L,
                449_999L to 300_000L,
                749_999L to 600_000L,
                1_049_999L to 900_000L,
                1_499_999L to 1_200_000L,
                2_699_999L to 1_800_000L,
                5_399_999L to 3_600_000L,
                8_999_999L to 7_200_000L,
                16_199_999L to 10_800_000L,
                32_399_999L to 21_600_000L,
                86_399_999L to 43_200_000L,
                604_799_999L to 86_400_000L,
                1_814_399_999L to 604_800_000L,
                3_628_799_999L to 2_592_000_000L,
                3_628_800_000L to 31_536_000_000L,
            )

        assertEquals(expected, expected.mapValues { (exact, _) -> QueryInterval.round(exact.toDouble()) })
    }

    @Test
    fun `reads an interval`() {
        val expected =
            mapOf(
                "90" to 90_000L,
                "1.5m" to 60_000L,
                "2h" to 7_200_000L,
                "20ms" to 20L,
                "1w" to 604_800_000L,
                "soon" to null,
                "\u0663m" to null,
            )

        assertEquals(expected, expected.mapValues { (text, _) -> QueryInterval.parse(text) })
    }

    @Test
    fun `reads the relative time of a panel`() {
        val expected =
            mapOf(
                "5m" to TimeWindow(from = "now-5m", to = "now"),
                "1h" to TimeWindow(from = "now-1h", to = "now"),
                "13h" to TimeWindow(from = "now-13h", to = "now"),
                "+3h" to TimeWindow(from = "now", to = "now+3h"),
                "now/d" to TimeWindow(from = "now/d", to = "now"),
                "now/w" to TimeWindow(from = "now/w", to = "now"),
                "now/M" to TimeWindow(from = "now/M", to = "now"),
                "now/y" to TimeWindow(from = "now/y", to = "now"),
                "soon" to null,
                "now/h" to null,
                "\u0663h" to null,
            )

        assertEquals(expected, expected.mapValues { (text, _) -> textRange(text) })
    }
}
