package org.dr460nf1r3.dragoneye.core.alerts

/** What one new silence is for. */
public data class SilenceTarget(
    val alerts: List<Alert>,
    /** All alerts of the profile that fire, also the ones that no screen shows. The silence is compared with them. */
    val firing: List<Alert>,
    /** The alerts of the whole action, if it makes a silence for each of them. None of them is left out. */
    val selected: List<Alert> = alerts,
)
