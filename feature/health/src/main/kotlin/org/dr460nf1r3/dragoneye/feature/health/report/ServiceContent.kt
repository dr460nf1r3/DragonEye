package org.dr460nf1r3.dragoneye.feature.health.report

import androidx.compose.runtime.Immutable

/** All that one card shows. */
@Immutable
internal data class ServiceContent(
    val report: ServiceReport,
    val facts: List<HealthFact>,
)
