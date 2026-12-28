package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration

/** What a Prometheus data source has when its settings do not name an interval. */
internal const val DEFAULT_SCRAPE_INTERVAL = "15s"

private const val DEFAULT_MINIMUM = 15_000L
private val INTERVAL = Regex("""([0-9]+)(?:\.[0-9]+)?(ms|[smhdwMy])?""")

/**
 * The distance between two points of a graph, with the same steps as in Grafana.
 *
 * Ported from packages/grafana-data/src/datetime/rangeutil.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal object QueryInterval {
    private const val LONGEST = 31_536_000_000L

    // Each interval in milliseconds, after the first exact interval that is too long for it.
    private val STEPS =
        listOf(
            10L to 1L,
            15L to 10L,
            35L to 20L,
            75L to 50L,
            150L to 100L,
            350L to 200L,
            750L to 500L,
            1_500L to 1_000L,
            3_500L to 2_000L,
            7_500L to 5_000L,
            12_500L to 10_000L,
            17_500L to 15_000L,
            25_000L to 20_000L,
            45_000L to 30_000L,
            90_000L to 60_000L,
            210_000L to 120_000L,
            450_000L to 300_000L,
            750_000L to 600_000L,
            1_050_000L to 900_000L,
            1_500_000L to 1_200_000L,
            2_700_000L to 1_800_000L,
            5_400_000L to 3_600_000L,
            9_000_000L to 7_200_000L,
            16_200_000L to 10_800_000L,
            32_400_000L to 21_600_000L,
            86_400_000L to 43_200_000L,
            604_800_000L to 86_400_000L,
            1_814_400_000L to 604_800_000L,
            3_628_800_000L to 2_592_000_000L,
        )

    private val UNITS =
        mapOf(
            "ms" to 1L,
            "s" to 1_000L,
            "m" to 60_000L,
            "h" to 3_600_000L,
            "d" to 86_400_000L,
            "w" to 604_800_000L,
            "M" to 2_592_000_000L,
            "y" to LONGEST,
        )

    private val TEXT_UNITS = listOf("y", "d", "h", "m", "s", "ms").map { it to UNITS.getValue(it) }

    /** Prometheus has a default scrape interval, which replaces a [minimum] that is not an interval. */
    fun milliseconds(
        range: TimeRange,
        points: Int,
        minimum: String,
    ): Long {
        val exact = Duration.between(range.start, range.end).toMillis().toDouble() / points
        return round(exact).coerceAtLeast(millisecondsOf(minimum))
    }

    fun round(milliseconds: Double): Long = STEPS.firstOrNull { (limit, _) -> milliseconds < limit }?.second ?: LONGEST

    fun millisecondsOf(scrapeInterval: String): Long = parse(scrapeInterval) ?: DEFAULT_MINIMUM

    /** The largest unit that is not zero, so 90 seconds are `1m`. */
    fun text(milliseconds: Long): String {
        val (unit, length) = TEXT_UNITS.first { (_, length) -> milliseconds >= length }
        return "${milliseconds / length}$unit"
    }

    /**
     * A number without a unit is in seconds. Grafana drops the part after the decimal point. The sign ">" is from old
     * dashboards and has no meaning.
     */
    fun parse(text: String): Long? =
        INTERVAL.matchEntire(text.trim().removePrefix(">"))?.let { match ->
            val (number, unit) = match.destructured
            number.toLongOrNull()?.times(UNITS.getValue(unit.ifEmpty { "s" }))
        }
}
