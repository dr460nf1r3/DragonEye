package org.dr460nf1r3.dragoneye.core.chart.event

import org.dr460nf1r3.dragoneye.core.look.Severity

internal data class AlertMark(
    val start: Long,
    val end: Long,
    val isFiring: Boolean,
    val severity: Severity,
)
