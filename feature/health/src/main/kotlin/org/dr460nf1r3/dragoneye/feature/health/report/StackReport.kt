package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.health.problems
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceReport.Gap

private val SOLVABLE = listOf(StackError.SignedOut, StackError.LocalNetworkBlocked)

/** What the screen marks, and in which order. */
internal data class StackReport(
    /** The services of the profile, one with a problem first. */
    val services: List<ServiceReport>,
    val problems: List<HealthProblem>,
) {
    /** False if the app could not read a value, so there can be a problem that it does not know. */
    val isComplete: Boolean = services.all { it.gaps.isEmpty() }

    val severity: Severity =
        when {
            problems.isNotEmpty() -> services.filter { it.problems.isNotEmpty() }.maxOf { it.severity }
            isComplete -> Severity.OK
            else -> Severity.NEUTRAL
        }

    /** The errors that the user can solve with one tap. */
    val solvable: List<StackError> = SOLVABLE.filter { error -> services.any { error in it.errors } }
}

/** The parts of a service in the order of the screen. The reading of the [main] part says if the service runs. */
private class Parts(
    main: Pair<Part, Reading<*>>,
    vararg others: Pair<Part, Reading<*>>,
) {
    val status: Reading<*> = main.second
    val all: List<Pair<Part, Reading<*>>> = listOf(main, *others)
}

internal fun StackHealth.report(): StackReport {
    val problems = problems()
    val services =
        Service.entries.mapNotNull { service ->
            val parts = partsOf(service)
            val isConfigured = parts.status != Reading.NotConfigured
            if (isConfigured) reportOf(service, parts, problems.filter { it.service == service }) else null
        }
    val worstFirst = compareByDescending<ServiceReport> { it.problems.isNotEmpty() }.thenByDescending { it.urgency }
    return StackReport(services.sortedWith(worstFirst), problems)
}

private fun StackHealth.partsOf(service: Service): Parts =
    when (service) {
        Service.GRAFANA -> {
            Parts(Part.STATUS to grafana)
        }

        Service.PROMETHEUS -> {
            Parts(
                Part.VERSION to prometheus.version,
                Part.RUNTIME to prometheus.runtime,
                Part.STORAGE to prometheus.storage,
                Part.TARGETS to prometheus.targets,
                Part.RULES to prometheus.rules,
            )
        }

        Service.ALERTMANAGER -> {
            Parts(
                Part.STATUS to alertmanager.status,
                Part.CONFIGURATION to alertmanager.metrics.configuration,
                Part.NOTIFICATIONS to alertmanager.metrics.failures,
            )
        }

        Service.RELAY -> {
            Parts(Part.STATUS to relay)
        }
    }

private fun reportOf(
    service: Service,
    parts: Parts,
    problems: List<HealthProblem>,
): ServiceReport {
    val gaps = gapsIn(parts)
    val found = if (parts.status is Reading.Failed) problems - service.failure else problems
    val marks = found.map { it.severity } + gaps.mapNotNull { gap -> gap.error?.severity }
    val calm = if (parts.status is Reading.Known) Severity.OK else Severity.NEUTRAL
    return ServiceReport(service = service, severity = marks.maxOrNull() ?: calm, problems = problems, gaps = gaps)
}

private fun gapsIn(parts: Parts): List<Gap> =
    parts.all
        .mapNotNull { (part, reading) -> reading.missing()?.let { it to part } }
        .groupBy({ (reading, _) -> reading }, { (_, part) -> part })
        .map { (reading, missing) -> Gap(reading, missing.takeIf { it.size < parts.all.size }.orEmpty()) }

private fun Reading<*>.missing(): Reading<Nothing>? =
    when (this) {
        is Reading.Known, Reading.NotConfigured -> null
        is Reading.NotPermitted -> this
        Reading.NotAvailable -> Reading.NotAvailable
        is Reading.Failed -> this
    }

// NEUTRAL is the last severity, but it is not worse than the others.
private val ServiceReport.urgency: Int
    get() = if (severity == Severity.NEUTRAL) Severity.OK.ordinal else severity.ordinal
