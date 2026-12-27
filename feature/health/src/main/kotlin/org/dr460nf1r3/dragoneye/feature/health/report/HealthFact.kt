package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.health.HealthProblem

/** One known value. With a [problem] the screen marks it. */
internal data class HealthFact(
    val label: String,
    val value: String,
    val problem: HealthProblem? = null,
)
