package org.dr460nf1r3.dragoneye.core.chart.format

import java.time.ZoneOffset
import java.util.Locale

private const val PERCENT_UNIT = "percentunit"

/** The text of a share, for example 25 % for 0.25. */
internal fun percentText(
    share: Double,
    tickDecimals: Int? = null,
): String {
    val percentDecimals = tickDecimals?.let { (it - 2).coerceAtLeast(0) }
    return PERCENT_FORMAT.format(share, percentDecimals).asText()
}

private val PERCENT_FORMAT = unitFormatOf(PERCENT_UNIT, Region(Locale.ROOT, ZoneOffset.UTC))
