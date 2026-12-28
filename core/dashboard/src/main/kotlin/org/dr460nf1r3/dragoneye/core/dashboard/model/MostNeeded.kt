package org.dr460nf1r3.dragoneye.core.dashboard.model

private val NEEDED =
    compareByDescending<ChartEvent> { it.isActive }.thenByDescending { it.isFiring }.thenByDescending { it.start }

/** At most [limit] events in their order. Of too many, the alerts that fire now stay, and then the newest events. */
public fun <T : ChartEvent> List<T>.mostNeeded(limit: Int): List<T> =
    if (size > limit) sortedWith(NEEDED).take(limit) else this

private val ChartEvent.isActive: Boolean get() = this is ChartEvent.AlertState && this.isActive

private val ChartEvent.isFiring: Boolean get() = this is ChartEvent.AlertState && isFiring && isActive
