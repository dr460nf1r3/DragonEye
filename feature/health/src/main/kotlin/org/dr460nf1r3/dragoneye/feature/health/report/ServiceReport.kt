package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

internal data class ServiceReport(
    val service: Service,
    /** The worst of the [problems] and of the [errors]. */
    val severity: Severity,
    val problems: List<HealthProblem>,
    val gaps: List<Gap>,
) {
    val errors: List<StackError>
        get() = gaps.mapNotNull { it.error }

    /** Why the app does not know some values. The [parts] are empty if it knows nothing about the service. */
    data class Gap(
        val reading: Reading<Nothing>,
        val parts: List<Part>,
    ) {
        val error: StackError?
            get() = (reading as? Reading.Failed)?.error
    }
}
