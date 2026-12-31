package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.NO_OPTIONS
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.SERVER_EXPRESSION_SOURCE
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

private val PROMETHEUS = SAMPLE_PROFILE.prometheusUid

class PanelExpressionTest {
    private val job = customVariable("job", optionsOf("app", "node"), MULTI)

    @Test
    fun `has the values of the variables, and the macros stay`() =
        runTest {
            val query = panel("1").asking("rate(up{job=\"\$job\"}[\$__rate_interval])")

            val expected =
                PanelExpression(
                    refId = "A",
                    expression = "rate(up{job=\"app\"}[\$__rate_interval])",
                    isGraph = true,
                    window = LAST_HOUR,
                )
            assertEquals(listOf(expected), expressions(EngineBench(this), query, variables = listOf(job)))
        }

    @Test
    fun `a copy of a repeated panel has its own value`() =
        runTest {
            val bench = EngineBench(this)
            val repeated = panel("1", repeat = "job").asking("up{job=\"\$job\"}")
            val source = dashboard(rowOf(repeated), variables = listOf(job))
            val resolved = bench.resolve(source, selecting("job" to chosen("app", "node")))
            val keys = resolved.rows.flatMap { it.panels }.map { it.key }

            val texts = keys.flatMap { bench.viewer.expressions(viewOf(resolved), it) }.map { it.expression }
            assertEquals(listOf("up{job=\"app\"}", "up{job=\"node\"}"), texts)
        }

    @Test
    fun `only has the queries that the console can run`() =
        runTest {
            val source = customVariable("source", optionsOf(PROMETHEUS))
            val targets =
                listOf(
                    target("up").copy(refId = "A", sourceUid = "\$source", isInstant = true, isRange = false),
                    target("rate({job=\"app\"}[1m])").copy(refId = "B", sourceUid = "influx"),
                    target("\$A * 2").copy(refId = "C", sourceUid = SERVER_EXPRESSION_SOURCE),
                    target(" ").copy(refId = "D", sourceUid = PROMETHEUS),
                    logTarget("rate({job=\"app\"}[1m])").copy(refId = "E"),
                    logTarget("{job=\"app\"}").copy(refId = "F"),
                )

            val queries = expressions(EngineBench(this), panel("1").copy(targets = targets), variables = listOf(source))
            assertEquals(listOf("A" to false, "E" to true), queries.map { it.refId to it.isGraph })
            assertEquals(listOf(null, "loki"), queries.map { it.lokiSource })
        }

    @Test
    fun `a panel with its own time gives that time`() =
        runTest {
            val shifted = panel("1", query = NO_OPTIONS.copy(timeShift = "1d")).asking("up")

            val end = START.minusSeconds(86_400)
            val window =
                TimeWindow(
                    from = end.minusSeconds(3_600).toEpochMilli().toString(),
                    to = end.toEpochMilli().toString(),
                )
            assertEquals(listOf(window), expressions(EngineBench(this), shifted).map { it.window })
        }

    @Test
    fun `an unknown panel has no queries`() =
        runTest {
            val bench = EngineBench(this)
            val view = viewOf(bench.resolve(dashboard(rowOf(panel("1").asking("up")))))

            assertEquals(emptyList<PanelExpression>(), bench.viewer.expressions(view, PanelKey("2")))
        }

    @Test
    fun `a panel with log lines gives each of its queries, with its own data source`() =
        runTest {
            val source = customVariable("logs", optionsOf("other-loki"))
            val jobs =
                customVariable(
                    name = "job",
                    options = optionsOf("app", "node"),
                    choice = MULTI,
                    saved = chosen("app", "node"),
                )
            val targets =
                listOf(
                    logTarget($$"""{job=~"$job"} |= "error"""").copy(sourceUid = "\$logs"),
                    logTarget(" ").copy(refId = "B"),
                    logTarget("{app=\"web.1\"}").copy(refId = "C"),
                )
            val panels =
                listOf(PanelContent.Logs(), LogsTableContent()).map { panel("1").copy(content = it, targets = targets) }

            val expected =
                listOf(
                    PanelLogs.Lines(
                        refId = "A",
                        expression = """{job=~"app|node"} |= "error"""",
                        source = "other-loki",
                        window = LAST_HOUR,
                    ),
                    PanelLogs.Lines(
                        refId = "C",
                        expression = "{app=\"web.1\"}",
                        source = "loki",
                        window = LAST_HOUR,
                    ),
                )
            panels.forEach { panel ->
                assertEquals(expected, logs(EngineBench(this), panel, listOf(jobs, source)))
            }
        }

    @Test
    fun `a Prometheus panel gives its first query, with the time of the panel`() =
        runTest {
            val targets = listOf(target("up{job=\"\$job\"}"), target("node_load1").copy(refId = "B"))
            val sent = targets.map { it.copy(sourceUid = PROMETHEUS) }
            val panel = panel("1", query = NO_OPTIONS.copy(timeShift = "1d")).copy(targets = sent)

            val yesterday = TimeRange(start = START.minusSeconds(90_000), end = START.minusSeconds(86_400)).toWindow()
            assertEquals(
                listOf(PanelLogs.Related("up{job=\"app\"}", yesterday)),
                logs(EngineBench(this), panel, listOf(job)),
            )
        }

    @Test
    fun `a panel leads to no logs without a data source for them`() =
        runTest {
            val panel = panel("1").asking("up{job=\"node\"}")

            assertEquals(
                emptyList<PanelLogs>(),
                logs(EngineBench(this), panel, profile = SAMPLE_PROFILE.copy(lokiUid = null)),
            )
        }

    @Test
    fun `the lines of another panel type and the queries of other data sources lead to no logs`() =
        runTest {
            val other = panel("1").copy(targets = listOf(target("up").copy(sourceUid = "influx")))
            val rate = panel("1").copy(targets = listOf(logTarget("rate({job=\"app\"}[1m])")))

            assertEquals(emptyList<PanelLogs>(), logs(EngineBench(this), other))
            assertEquals(emptyList<PanelLogs>(), logs(EngineBench(this), rate))
        }

    private fun logTarget(expression: String) =
        target(expression).copy(sourceUid = "loki", loki = LokiOptions(maxLines = 100))

    private suspend fun logs(
        bench: EngineBench,
        panel: Panel,
        variables: List<Variable> = emptyList(),
        profile: Profile = SAMPLE_PROFILE.copy(lokiUid = "loki"),
    ): List<PanelLogs> {
        val resolved = bench.resolve(dashboard(rowOf(panel), variables = variables))
        return bench.viewer.logs(viewOf(resolved).copy(profile = profile), panel.key)
    }

    private fun Panel.asking(expression: String): Panel =
        copy(targets = listOf(target(expression).copy(sourceUid = PROMETHEUS)))

    private suspend fun expressions(
        bench: EngineBench,
        panel: Panel,
        variables: List<Variable> = emptyList(),
    ): List<PanelExpression> {
        val resolved = bench.resolve(dashboard(rowOf(panel), variables = variables))
        return bench.viewer.expressions(viewOf(resolved), panel.key)
    }
}
