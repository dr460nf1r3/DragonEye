package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

private const val NOW = "now"
private val LENGTH = Regex("""now[-+]\d+(?:f[Qy]|[yMwdhmsQ])""")
private val ROUNDED = setOf("now/d", "now/w", "now/M", "now/y", "now/fQ", "now/fy")

/**
 * Reads the time that a panel has instead of the time of its dashboard, for example `6h` or `now/d`. Null if it is not
 * valid.
 * Ported from packages/grafana-data/src/datetime/rangeutil.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun textRange(text: String): TimeWindow? {
    val isPast = !text.startsWith("+")
    val time =
        when {
            NOW in text -> text
            isPast -> "$NOW-$text"
            else -> NOW + text
        }
    return when {
        time !in ROUNDED && !LENGTH.matchesAt(time, 0) -> null
        isPast -> TimeWindow(from = time, to = NOW)
        else -> TimeWindow(from = NOW, to = time)
    }
}
