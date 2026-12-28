package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

/** What the [search] finds with the [pattern]. Null if the pattern is not readable or needs too many steps. */
internal fun <T> searching(
    pattern: String,
    search: DashboardRegex.() -> T,
): T? =
    try {
        DashboardRegex.parse(pattern)?.search()
    } catch (_: SlowRegexException) {
        null
    }
