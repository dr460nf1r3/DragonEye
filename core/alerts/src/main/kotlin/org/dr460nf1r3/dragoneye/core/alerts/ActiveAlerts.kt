package org.dr460nf1r3.dragoneye.core.alerts

/** The states of an alert that needs attention. A new alert is not compared with the silences yet, so it counts. */
public val ACTIVE_STATES: Set<AlertState> = setOf(AlertState.ACTIVE, AlertState.UNPROCESSED)

/** How many alerts of each severity are active, the worst one first. A severity without an alert is missing. */
public fun Iterable<Alert>.activeBySeverity(): Map<AlertSeverity, Int> =
    filter { it.state in ACTIVE_STATES }
        .groupingBy { it.severity }
        .eachCount()
        .toSortedMap()
