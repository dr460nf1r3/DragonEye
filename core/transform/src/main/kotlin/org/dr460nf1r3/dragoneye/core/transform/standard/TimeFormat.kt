package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val DEVICE_ZONE = "browser"
private const val UTC = "utc"
private const val INVALID = "Invalid date"

/** Without a [pattern], the text has the form of ISO 8601. */
internal class TimeFormat(
    pattern: String?,
    private val zone: ZoneId,
) {
    private val pattern = pattern?.let(::MomentPattern)

    fun textOf(epochMilliseconds: Long?): String {
        val time = epochMilliseconds?.let(Instant::ofEpochMilli)?.atZone(zone)
        return when {
            time == null -> INVALID
            pattern == null -> DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(time.truncatedTo(ChronoUnit.SECONDS))
            else -> pattern.textOf(time)
        }
    }
}

/**
 * The zone that the options of a transformation name.
 * Ported from packages/grafana-data/src/datetime/common.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun zoneOf(
    name: String,
    zones: Zones,
): ZoneId =
    when (name) {
        "", DEVICE_ZONE -> zones.device
        UTC -> ZoneId.of("UTC")
        else -> namedZone(name) ?: zones.device
    }

private fun namedZone(name: String): ZoneId? =
    try {
        ZoneId.of(name)
    } catch (_: DateTimeException) {
        null
    }
