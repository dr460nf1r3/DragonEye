package org.dr460nf1r3.dragoneye.core.dashboard.variables

/** One place that fits a [DashboardRegex]. A group is null if the text fits without it. */
public data class RegexMatch(
    val range: IntRange,
    /** The first one is the whole place. */
    val groups: List<String?>,
    val named: Map<String, String?>,
) {
    val value: String get() = groups.first().orEmpty()
}
