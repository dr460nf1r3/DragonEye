package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth.Share
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.health.HEALTHY
import org.dr460nf1r3.dragoneye.feature.health.PROBLEMS
import org.dr460nf1r3.dragoneye.feature.health.allAre
import org.dr460nf1r3.dragoneye.feature.health.report.ServiceReport.Gap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StackReportTest {
    private val unreachable = Reading.Failed(StackError.Unreachable)
    private val hidden = Reading.NotPermitted(reason = null)

    @Test
    fun `a healthy stack has all services in their order`() {
        val report = HEALTHY.report()

        assertEquals(Service.entries, report.order())
        assertEquals(List(4) { Severity.OK } + Severity.OK, report.services.map { it.severity } + report.severity)
        assertTrue(report.isComplete)
    }

    @Test
    fun `each problem is at one service`() {
        val report = PROBLEMS.report()
        val failures = Service.entries.map { it.failure } - HealthProblem.GRAFANA_FAILS

        assertEquals(HealthProblem.entries - failures.toSet(), report.services.flatMap { it.problems }.sorted())
        assertEquals(Severity.CRITICAL, report.severity)
    }

    @Test
    fun `a service with a problem is before the others, and the worst one is the first`() {
        val down = HEALTHY.prometheus.copy(targets = Reading.Known(Share(failed = 1, total = 5)))

        val one = HEALTHY.copy(prometheus = down).report()
        assertEquals(listOf(Service.PROMETHEUS, Service.GRAFANA, Service.ALERTMANAGER, Service.RELAY), one.order())
        assertEquals(Severity.WARNING, one.severity)

        val two = HEALTHY.copy(prometheus = down, relay = unreachable).report()
        assertEquals(listOf(Service.RELAY, Service.PROMETHEUS, Service.GRAFANA, Service.ALERTMANAGER), two.order())
        assertEquals(Severity.CRITICAL, two.severity)
    }

    @Test
    fun `a service that is not in the profile has no card and leaves no gap`() {
        val report =
            HEALTHY
                .copy(alertmanager = allAre(Reading.NotConfigured).alertmanager, relay = Reading.NotConfigured)
                .report()

        assertEquals(listOf(Service.GRAFANA, Service.PROMETHEUS), report.order())
        assertTrue(report.isComplete)
    }

    @Test
    fun `the same error of all parts is one gap of the whole service`() {
        val report = allAre(unreachable).report()

        assertEquals(List(4) { listOf(Gap(unreachable, parts = emptyList())) }, report.services.map { it.gaps })
    }

    @Test
    fun `different reasons are different gaps with their parts`() {
        val prometheus = HEALTHY.prometheus.copy(storage = hidden, targets = unreachable, rules = hidden)
        val report = HEALTHY.copy(prometheus = prometheus).report()

        val gaps = listOf(Gap(hidden, listOf(Part.STORAGE, Part.RULES)), Gap(unreachable, listOf(Part.TARGETS)))
        assertEquals(gaps, report.reportOf(Service.PROMETHEUS).gaps)
        assertFalse(report.isComplete)
    }

    /** `problems()` only looks at the version, but the card must not be green next to its own error. */
    @Test
    fun `an error in a part marks the card and is not counted`() {
        val report = HEALTHY.copy(prometheus = HEALTHY.prometheus.copy(storage = unreachable)).report()

        assertEquals(Severity.CRITICAL, report.reportOf(Service.PROMETHEUS).severity)
        assertEquals(emptyList<HealthProblem>(), report.problems)
        assertEquals(Severity.NEUTRAL, report.severity)
    }

    @Test
    fun `a service that nobody may read is neither good nor bad`() {
        val report = HEALTHY.copy(relay = hidden).report()

        assertEquals(Severity.NEUTRAL, report.reportOf(Service.RELAY).severity)
        assertEquals(Severity.NEUTRAL, report.severity)
        assertFalse(report.isComplete)
    }

    @Test
    fun `only the version says if Prometheus runs`() {
        val versionOnly = allAre(hidden).prometheus.copy(version = HEALTHY.prometheus.version)
        val noVersion = HEALTHY.prometheus.copy(version = hidden)

        val severities =
            listOf(versionOnly, noVersion).map { prometheus ->
                HEALTHY
                    .copy(prometheus = prometheus)
                    .report()
                    .reportOf(Service.PROMETHEUS)
                    .severity
            }
        assertEquals(listOf(Severity.OK, Severity.NEUTRAL), severities)
    }

    @Test
    fun `an ended session is solvable one time and is not critical`() {
        val report = allAre(Reading.Failed(StackError.SignedOut)).copy(relay = unreachable).report()

        assertEquals(listOf(StackError.SignedOut), report.solvable)
        assertEquals(Severity.INFO, report.reportOf(Service.GRAFANA).severity)
    }

    private fun StackReport.order() = services.map { it.service }

    private fun StackReport.reportOf(service: Service) = services.single { it.service == service }
}
