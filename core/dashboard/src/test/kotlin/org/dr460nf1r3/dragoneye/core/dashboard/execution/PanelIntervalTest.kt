package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.NO_OPTIONS
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.ZoneId
import java.time.ZoneOffset

class PanelIntervalTest {
    private val PanelRequest.expression get() = targets.single().expression

    private val intervals = mapOf("prom" to "2m", "fast" to "5s")

    @Test
    fun `the scrape interval of the data source is the minimum`() {
        assertEquals(120_000L, requestOf(panel("1")).intervalMilliseconds)
        assertEquals(5_000L, requestOf(panelOf("fast")).intervalMilliseconds)
    }

    @Test
    fun `a variable can select the data source`() {
        val source = customVariable("source", optionsOf("fast"))

        val request = requestOf(panelOf("\${source}"), variables = listOf(source))

        assertEquals(5_000L, request.intervalMilliseconds)
    }

    @Test
    fun `a data source without a scrape interval has the default of Prometheus`() {
        assertEquals(15_000L, requestOf(panelOf("other")).intervalMilliseconds)
    }

    @Test
    fun `the interval of the panel wins over the scrape interval`() {
        val fine = panel("1", query = NO_OPTIONS.copy(minInterval = "30s"))

        assertEquals(30_000L, requestOf(fine).intervalMilliseconds)
    }

    @Test
    fun `a panel with several data sources has no minimum`() {
        assertEquals(2_000L, requestOf(panelOf("prom", "fast"), width = 2_000).intervalMilliseconds)
        assertEquals(120_000L, requestOf(panelOf("prom", "prom"), width = 2_000).intervalMilliseconds)
    }

    @Test
    fun `the automatic interval divides the time range into its steps`() {
        val automatic = intervalVariable(Variable.Interval.Automatic(steps = 30, minimum = "10s"))

        listOf("\$__auto", "\$__auto_interval_step", "\$__auto_interval").forEach { value ->
            assertEquals(value, "rate(up[2m])", expressionWith(automatic, selecting("step" to chosen(value))))
        }
    }

    @Test
    fun `the automatic interval has a minimum`() {
        val automatic = intervalVariable(Variable.Interval.Automatic(steps = 1_000, minimum = "90s"))

        assertEquals("rate(up[1m])", expressionWith(automatic, selecting("step" to chosen("\$__auto"))))
    }

    @Test
    fun `an old macro of the automatic interval has its value`() {
        val automatic = intervalVariable(Variable.Interval.Automatic(steps = 30, minimum = "10s"))
        val panel = panel("1", expression = "rate(up[\$__auto_interval_step])")

        assertEquals("rate(up[2m])", requestOf(panel, variables = listOf(automatic)).expression)
    }

    @Test
    fun `the user sees the word auto and not the interval`() =
        runTest {
            val automatic = intervalVariable(Variable.Interval.Automatic(steps = 30, minimum = "10s"))
            val panel = panel("1", title = "Every \$step")

            val resolved = EngineBench(this).resolve(dashboard(rowOf(panel), variables = listOf(automatic)))

            assertEquals(
                "Every auto",
                resolved.rows
                    .single()
                    .panels
                    .single()
                    .title,
            )
            assertEquals(
                listOf("auto", "5m"),
                resolved.variables
                    .single()
                    .options
                    .map { it.text },
            )
        }

    @Test
    fun `a saved automatic interval has the default steps when the variable has none`() {
        val fixed = intervalVariable(automatic = null)

        assertEquals("rate(up[2m])", expressionWith(fixed.copy(saved = chosen("\$__auto")), VariableSelection()))
    }

    @Test
    fun `the request has the zone of the dashboard`() {
        val tokyo = dashboard(rowOf(panel("1"))).copy(timeZone = DashboardZone.Fixed("Asia/Tokyo"))

        assertEquals(ZoneId.of("Asia/Tokyo"), requestOf(tokyo).zone)
        assertEquals(ZoneOffset.UTC, requestOf(panel("1")).zone)
    }

    @Test
    fun `the period follows the zone of the phone while the app runs`() =
        runTest {
            val bench = EngineBench(this)
            val today = TimeWindow(from = "now/d", to = "now")
            val view = viewOf(bench.resolve(dashboard(rowOf(panel("1")))), "1").copy(window = today)

            bench.viewer.panels(view).last()
            bench.zone.zone = ZoneOffset.ofHours(9)
            bench.viewer.panels(view).last()

            val lengths = bench.panels.requests.map { Duration.between(it.range.start, START).toHours() }
            assertEquals(listOf(12L, 21L), lengths)
        }

    private fun panelOf(vararg sources: String): Panel {
        val targets = sources.mapIndexed { index, uid -> target("up").copy(refId = "$index", sourceUid = uid) }
        return panel("1").copy(targets = targets)
    }

    private fun intervalVariable(automatic: Variable.Interval.Automatic?) =
        Variable.Interval(
            name = "step",
            label = null,
            isHidden = false,
            saved = null,
            options = optionsOf("5m"),
            automatic = automatic,
        )

    private fun expressionWith(
        variable: Variable,
        selection: VariableSelection,
    ): String =
        requestOf(
            dashboard(rowOf(panel("1", expression = "rate(up[\$step])")), variables = listOf(variable)),
            selection,
        ).expression

    private fun requestOf(
        panel: Panel,
        variables: List<Variable> = emptyList(),
        width: Int = 1_000,
    ) = requestOf(dashboard(rowOf(panel), variables = variables), width = width)

    private fun requestOf(
        dashboard: Dashboard,
        selection: VariableSelection = VariableSelection(),
        width: Int = 1_000,
    ): PanelRequest {
        lateinit var request: PanelRequest
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard.copy(scrapeIntervals = intervals), selection)
            bench.viewer.panels(viewOf(resolved, "1", width = width).copy(window = LAST_HOUR)).last()
            request = bench.panels.requests.single()
        }
        return request
    }
}
