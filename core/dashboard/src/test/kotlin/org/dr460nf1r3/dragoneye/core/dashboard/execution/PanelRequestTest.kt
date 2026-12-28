package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.NO_OPTIONS
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.target
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

private val NO_LEGEND = LegendOptions(isVisible = false, isTable = false, calculations = emptyList())

class PanelRequestTest {
    private val hour = periodOf(start = START.minusSeconds(3_600), end = START)

    @Test
    fun `replaces the variables and leaves the macros of the data source`() =
        runTest {
            val template =
                target("rate(up{job=\"\$job\"}[\$__rate_interval]) + up[\$__range:\$__interval]")
                    .copy(sourceUid = "\${source}", legend = "\$job {{instance}}", minStep = "\$step")

            val request = requestOf(this, panel("1").copy(targets = listOf(template)))

            val expected =
                template.copy(
                    sourceUid = "uid-1",
                    expression = "rate(up{job=\"node\"}[\$__rate_interval]) + up[\$__range:\$__interval]",
                    legend = "node {{instance}}",
                    minStep = "30s",
                )
            assertEquals(listOf(expected), request.targets)
        }

    @Test
    fun `gives the values of a variable to Loki in the form of Loki`() =
        runTest {
            val bench = EngineBench(this)
            val job = customVariable("job", optionsOf("a.b", "c"), MULTI)
            val query = target($$"""{job=~"$job"} |= "x" [$__auto]""").copy(legend = "\$job", loki = LokiOptions(40))
            val panel = panel("1").copy(targets = listOf(query))
            val resolved =
                bench.resolve(dashboard(rowOf(panel), variables = listOf(job)), selecting("job" to chosen("a.b", "c")))

            bench.viewer.panels(viewOf(resolved, "1")).last()

            val expected = query.copy(expression = $$"""{job=~"a\\.b|c"} |= "x" [$__auto]""", legend = "{a.b,c}")
            assertEquals(
                listOf(expected),
                bench.panels.requests
                    .single()
                    .targets,
            )
        }

    @Test
    fun `each copy of a repeated panel uses its own value`() =
        runTest {
            val bench = EngineBench(this)
            val job = customVariable("job", optionsOf("app", "node"), MULTI)
            val repeated = panel("1", expression = "up{job=\"\$job\"}", repeat = "job")
            val selection = selecting("job" to chosen("app", "node"))
            val resolved = bench.resolve(dashboard(rowOf(repeated), variables = listOf(job)), selection)
            val keys = resolved.rows.flatMap { it.panels }.map { it.key.value }

            bench.viewer.panels(viewOf(resolved, *keys.toTypedArray())).last()

            val expressions = bench.panels.requests.map { it.targets.single().expression }
            assertEquals(listOf("up{job=\"app\"}", "up{job=\"node\"}"), expressions)
        }

    @Test
    fun `gives the period in the expression`() =
        runTest {
            val request = requestOf(this, panel("1", expression = "up @ \${__to:date:seconds} > \$__from"))

            val expected = "up @ ${hour.end.epochSecond} > ${hour.start.toEpochMilli()}"
            assertEquals(expected, request.targets.single().expression)
        }

    @Test
    fun `asks for as many points as the panel has pixels, in steps`() =
        runTest {
            val points = listOf(0, 1_001, 1_099, 1_100).map { requestOf(this, panel("1"), width = it).maxDataPoints }

            assertEquals(listOf(100, 1_100, 1_100, 1_100), points)
        }

    @Test
    fun `asks for as many samples as a panel has columns, also if the dashboard asks for more`() =
        runTest {
            val history = panel("1").copy(content = StatusHistoryContent(NO_LEGEND))
            val queries = listOf(null, 0, 20, 500).map { history.copy(query = NO_OPTIONS.copy(maxDataPoints = it)) }

            assertEquals(listOf(45, 45, 20, 45), queries.map { requestOf(this, it, width = 45).maxDataPoints })
            assertEquals(1, requestOf(this, history, width = 0).maxDataPoints)
        }

    @Test
    fun `calculates the interval as Grafana does`() =
        runTest {
            val normal = requestOf(this, panel("1"))
            val limited =
                requestOf(this, panel("1", query = NO_OPTIONS.copy(minInterval = ">\$step", maxDataPoints = 60)))
            val coarse = requestOf(this, panel("1", query = NO_OPTIONS.copy(minInterval = "5m")))

            assertEquals(15_000L to 1_000, normal.intervalMilliseconds to normal.maxDataPoints)
            assertEquals(60_000L to 60, limited.intervalMilliseconds to limited.maxDataPoints)
            assertEquals(300_000L, coarse.intervalMilliseconds)
        }

    @Test
    fun `the time options of a panel change its period`() =
        runTest {
            val relative = NO_OPTIONS.copy(relativeTime = "6h")
            val shifted = NO_OPTIONS.copy(timeShift = "1d")
            val both = NO_OPTIONS.copy(relativeTime = "now/d", timeShift = "1d")
            val invalid = NO_OPTIONS.copy(relativeTime = "soon", timeShift = "1d")
            val withoutShift = NO_OPTIONS.copy(relativeTime = "6h", timeShift = "soon")

            val midnight = Instant.parse("2026-12-26T00:00:00Z")
            assertEquals(periodOf(start = START - Duration.ofHours(6), end = START), rangeWith(this, relative))
            assertEquals(hour.earlierByOneDay(), rangeWith(this, shifted))
            assertEquals(periodOf(start = midnight, end = START).earlierByOneDay(), rangeWith(this, both))
            assertEquals(hour, rangeWith(this, invalid))
            assertEquals(periodOf(start = START - Duration.ofHours(6), end = START), rangeWith(this, withoutShift))
        }

    @Test
    fun `the week starts on the first day in the language of the phone`() {
        val language = Locale.getDefault()
        val starts =
            try {
                listOf(Locale.US, Locale.GERMANY).map { locale ->
                    Locale.setDefault(locale)
                    QueryPeriod(START, ZoneOffset.UTC).rangeOf(TimeWindow(from = "now/w", to = "now"))?.start
                }
            } finally {
                Locale.setDefault(language)
            }

        assertEquals(listOf("2026-12-20T00:00:00Z", "2026-12-21T00:00:00Z"), starts.map { it?.toString() })
    }

    @Test
    fun `an absolute period wins over the relative time of a panel`() =
        runTest {
            val absolute = TimeWindow(from = "2026-12-20T00:00:00Z", to = "2026-12-21T00:00:00Z")

            val request = requestOf(this, panel("1", query = NO_OPTIONS.copy(relativeTime = "6h")), window = absolute)

            assertEquals(
                periodOf(start = Instant.parse(absolute.from), end = Instant.parse(absolute.to)),
                request.range,
            )
        }

    @Test
    fun `rounds the period in the zone of the dashboard`() =
        runTest {
            val today = TimeWindow(from = "now/d", to = "now")

            val fixed =
                requestOf(test = this, panel = panel("1"), window = today, zone = DashboardZone.Fixed("Asia/Tokyo"))
            val unknown =
                requestOf(test = this, panel = panel("1"), window = today, zone = DashboardZone.Fixed("Mars/Olympus"))

            assertEquals(Instant.parse("2026-12-25T15:00:00Z"), fixed.range.start)
            assertEquals(Instant.parse("2026-12-26T00:00:00Z"), unknown.range.start)
        }

    @Test
    fun `a window that is not a period is an error of each panel`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard(rowOf(panel("1"))))

            val states =
                bench.viewer.panels(viewOf(resolved, "1").copy(window = TimeWindow(from = "now", to = "now-1h"))).last()

            val error = (states.getValue(PanelKey("1")) as PanelState.Failed).error
            assertTrue("$error", error is StackError.Malformed)
        }

    private suspend fun rangeWith(
        test: TestScope,
        options: QueryOptions,
    ) = requestOf(test, panel("1", query = options)).range

    private suspend fun requestOf(
        test: TestScope,
        panel: Panel,
        width: Int = 1_000,
        window: TimeWindow = LAST_HOUR,
        zone: DashboardZone = DashboardZone.Device,
    ): PanelRequest {
        val bench = EngineBench(test)
        val variables =
            listOf("job" to "node", "source" to "uid-1", "step" to "30s")
                .map { (name, value) -> customVariable(name, optionsOf(value)) }
        val resolved = bench.resolve(dashboard(rowOf(panel), variables = variables).copy(timeZone = zone))
        bench.viewer.panels(viewOf(resolved, "1", width = width).copy(window = window)).last()
        return bench.panels.requests.single()
    }

    private fun TimeRange.earlierByOneDay() =
        periodOf(start = start - Duration.ofDays(1), end = end - Duration.ofDays(1))
}
