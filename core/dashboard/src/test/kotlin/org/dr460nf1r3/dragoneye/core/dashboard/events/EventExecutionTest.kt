package org.dr460nf1r3.dragoneye.core.dashboard.events

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.filterVariable
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val FIRING =
    ChartEvent.AlertState(start = START, end = START, name = "Down", severity = "critical", isFiring = true)

@OptIn(ExperimentalCoroutinesApi::class)
class EventExecutionTest {
    @Test
    fun `gives each chart its annotations and its alert states`() =
        runTest {
            val bench = EngineBench(this)
            bench.annotations.answer = { Outcome.Success(listOf(annotation("one", panelId = 1), annotation("all"))) }
            bench.alerts.states =
                Outcome.Success(AlertStates(byPanel = mapOf(PanelKey("2") to listOf(FIRING)), isIncomplete = false))
            val resolved = bench.resolve(dashboard(rowOf(chart("1"), chart("2"))))

            val events = bench.viewer.events(requestOf(resolved, query(OWN))).last()

            val expected =
                mapOf(
                    PanelKey("1") to listOf(annotation("one", panelId = 1), annotation("all")),
                    PanelKey("2") to listOf(annotation("all"), FIRING),
                )
            assertEquals(DashboardEvents(expected), events)
        }

    @Test
    fun `each copy of a repeated panel has the annotations of its original`() =
        runTest {
            val bench = EngineBench(this)
            bench.annotations.answer = { Outcome.Success(listOf(annotation("one", panelId = 1))) }
            val variables = listOf(customVariable("job", optionsOf("node", "prometheus"), MULTI))
            val resolved =
                bench.resolve(
                    dashboard(rowOf(chart("1").copy(repeat = "job")), variables = variables),
                    selecting("job" to chosen("node", "prometheus")),
                )

            val events = bench.viewer.events(requestOf(resolved, query(OWN))).last()

            assertEquals(listOf("1/job=node", "1/job=prometheus"), events.byPanel.keys.map { it.value })
            assertEquals(listOf(1, 1), events.byPanel.values.map { it.size })
        }

    @Test
    fun `asks for the alert states of the queries of the profile only`() =
        runTest {
            val bench = EngineBench(this)
            val other = chart("2").run { copy(targets = targets.map { it.copy(sourceUid = "other") }) }
            val logs =
                chart("4", expression = "vector(1)").run {
                    copy(targets = targets.map { it.copy(sourceUid = "loki", loki = LokiOptions(maxLines = 1)) })
                }
            val resolved =
                bench.resolve(
                    dashboard(
                        rowOf(chart(key = "1", expression = $$"up{job=\"$job\"}"), other, panel("3"), logs),
                        variables = listOf(customVariable("job", optionsOf("node"))),
                    ),
                )

            bench.viewer.events(requestOf(resolved)).last()

            val expected =
                AlertStateRequest(
                    expressions = mapOf(PanelKey("1") to listOf("up{job=\"node\"}")),
                    range = periodOf(start = START.minusSeconds(3_600), end = START),
                    resolution = 10.seconds,
                )
            assertEquals(listOf(expected), bench.alerts.requests)
        }

    @Test
    fun `the switch for the alert states prevents their query`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard(rowOf(chart("1"))))

            bench.viewer.events(requestOf(resolved).copy(hasAlertStates = false)).last()

            assertEquals(emptyList<AlertStateRequest>(), bench.alerts.requests)
        }

    @Test
    fun `full screen reads the events of its own chart`() =
        runTest {
            val bench = EngineBench(this)
            bench.annotations.answer = { Outcome.Success(listOf(annotation("all"))) }
            val resolved = bench.resolve(dashboard(rowOf(chart("1"), chart("2"))))

            val request = requestOf(resolved, query(OWN)).copy(panel = PanelKey("2"))
            val events = bench.viewer.events(request).last()

            assertEquals(setOf(PanelKey("2")), events.byPanel.keys)
            assertEquals(
                setOf(PanelKey("2")),
                bench.alerts.requests
                    .flatMap { it.expressions.keys }
                    .toSet(),
            )
        }

    @Test
    fun `replaces the variables, and each value of a tag is an own tag`() =
        runTest {
            val bench = EngineBench(this)
            val job = customVariable("job", optionsOf("node", "prometheus"), MULTI)
            val resolved =
                bench.resolve(
                    dashboard(rowOf(chart("1")), variables = listOf(job)),
                    selecting("job" to chosen("node", "prometheus")),
                )
            val tagged = Source.Tagged(tags = listOf("deploy", $$"job:$job"), isAnyEnough = true, limit = 5)
            val prometheus = Source.Prometheus(sourceUid = "prometheus", expression = $$"up{job=~\"$job\"}")

            bench.viewer.events(requestOf(resolved, query(tagged), query(prometheus))).last()

            val sent = bench.annotations.requests.map { it.query.source }
            assertEquals(tagged.copy(tags = listOf("deploy", "job:node", "prometheus")), sent.first())
            assertEquals(prometheus.copy(expression = "up{job=~\"(node|prometheus)\"}"), sent.last())
        }

    @Test
    fun `a query for events has the filters, and its texts have the values`() =
        runTest {
            val bench = EngineBench(this)
            val job = customVariable("job", optionsOf("""a"b"""))
            val dashboard = dashboard(rowOf(chart("1")), variables = listOf(job))
            val chosen =
                bench.resolve(
                    dashboard.copy(sourceTypes = mapOf("prometheus" to "prometheus")),
                    selecting("job" to chosen("""a"b""")),
                )
            val filters = filterVariable(LabelFilter("env", LabelFilter.Operator.EQUAL, listOf("test")))
            val resolved = chosen.copy(variables = chosen.variables + filters)
            val source =
                Source.Prometheus(
                    sourceUid = "prometheus",
                    expression = $$"up{job=\"$job\"}",
                    titleFormat = $$"$job of {{instance}}",
                    textFormat = $$"Restart of ${job}",
                )

            bench.viewer.events(requestOf(resolved, query(source, name = $$"Restarts of $job"))).last()

            val expected =
                source.copy(
                    expression = """up{job="a\"b"}[env=test]""",
                    titleFormat = """a"b of {{instance}}""",
                    textFormat = """Restart of a"b""",
                )
            val sent =
                bench.annotations.requests
                    .single()
                    .query
            assertEquals(expected, sent.source)
            assertEquals("""Restarts of a"b""", sent.name)
        }

    @Test
    fun `does not run a query that is off or that has no tag`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard(rowOf(chart("1"))))
            val untagged = query(TAGGED.copy(tags = listOf("")))

            val events = bench.viewer.events(requestOf(resolved, query(OWN).copy(isOn = false), untagged)).last()

            assertEquals(0, bench.annotations.requests.size)
            assertEquals(emptyList<EventNotice>(), events.notices)
        }

    @Test
    fun `the annotations and the panels together run four queries at once`() =
        runTest {
            val bench = EngineBench(this)
            bench.annotations.answer = {
                delay(1_000)
                Outcome.Success(emptyList())
            }
            bench.panels.answer = {
                delay(1_000)
                Outcome.Success(PanelData(frames = emptyList(), errors = emptyMap()))
            }
            val keys = List(3) { "$it" }.toTypedArray()
            val resolved = bench.resolve(dashboard(rowOf(*keys.map { chart(it, expression = "up$it") }.toTypedArray())))
            val queries = List(6) { query(OWN, name = "$it") }.toTypedArray()

            bench.viewer.events(requestOf(resolved, *queries).copy(hasAlertStates = false)).launchIn(backgroundScope)
            bench.viewer.panels(viewOf(resolved, *keys)).launchIn(backgroundScope)

            val started = { bench.annotations.requests.size + bench.panels.requests.size }
            runCurrent()
            assertEquals(4, started())
            advanceTimeBy(1_001)
            assertEquals(8, started())
            advanceTimeBy(1_000)
            assertEquals(9, started())
        }

    @Test
    fun `a notice says that an answer of Prometheus has the most annotations`() =
        runTest {
            val bench = EngineBench(this)
            bench.annotations.answer = { Outcome.Success(List(MOST_EVENTS) { index -> annotation("$index") }) }
            val resolved = bench.resolve(dashboard(rowOf(chart("1"))))
            val prometheus = query(Source.Prometheus(sourceUid = SAMPLE_PROFILE.prometheusUid, expression = "up"))

            val events = bench.viewer.events(requestOf(resolved, prometheus)).last()

            assertEquals(listOf(EventNotice.Limited(prometheus.name, MOST_EVENTS)), events.notices)
        }

    /** A query that fails shows nothing, so only its error matters. */
    @Test
    fun `a notice names a query that runs without a filter, next to the notice for its limit`() =
        runTest {
            val answers =
                mapOf(
                    "one" to Outcome.Success(listOf(annotation("fine"))),
                    "full" to Outcome.Success(List(MOST_EVENTS) { annotation("$it") }),
                    "refused" to Outcome.Failure(StackError.QueryFailed("parse error")),
                    "filtered" to Outcome.Success(emptyList()),
                )
            val bench = EngineBench(this)
            bench.annotations.answer = { answers.getValue(it.query.name) }
            val filters = filterVariable(LabelFilter("env", LabelFilter.Operator.EQUAL, listOf("test")))
            val dashboard = dashboard(rowOf(chart("1"))).copy(sourceTypes = mapOf("prometheus" to "prometheus"))
            val resolved = bench.resolve(dashboard).copy(variables = listOf(filters))
            val broken = Source.Prometheus(sourceUid = "prometheus", expression = "broken")
            val queries =
                arrayOf(
                    query(broken, name = "one"),
                    query(broken, name = "full"),
                    query(broken, name = "refused"),
                    query(broken.copy(expression = "up"), name = "filtered"),
                )

            val events = bench.viewer.events(requestOf(resolved, *queries)).last()

            val expected =
                listOf(
                    EventNotice.Unfiltered("one"),
                    EventNotice.Unfiltered("full"),
                    EventNotice.Limited("full", MOST_EVENTS),
                    EventNotice.Failed("refused", StackError.QueryFailed("parse error")),
                )
            assertEquals(expected, events.notices)
        }

    @Test
    fun `a notice names each query that shows less than Grafana`() =
        runTest {
            val bench = EngineBench(this)
            bench.annotations.answer = { request ->
                when (request.query.name) {
                    "full" -> Outcome.Success(List(3) { annotation("$it") })
                    "broken" -> Outcome.Failure(StackError.NotFound)
                    else -> Outcome.Success(listOf(annotation("fine")))
                }
            }
            bench.alerts.states = Outcome.Failure(StackError.Unreachable)
            val resolved = bench.resolve(dashboard(rowOf(chart("1"))))
            val queries =
                arrayOf(
                    query(Source.ThisDashboard(limit = 3), name = "full"),
                    query(OWN, name = "broken"),
                    query(OWN, name = "fine"),
                    query(Source.Unsupported, name = "loki"),
                    query(Source.Prometheus(sourceUid = "other", expression = "up"), name = "second"),
                )

            val events = bench.viewer.events(requestOf(resolved, *queries)).last()

            val expected =
                listOf(
                    EventNotice.Limited("full", limit = 3),
                    EventNotice.Failed("broken", StackError.NotFound),
                    EventNotice.Unsupported("loki"),
                    EventNotice.Unsupported("second"),
                    EventNotice.AlertsFailed(StackError.Unreachable),
                )
            assertEquals(expected, events.notices)
            assertEquals(listOf("full", "broken", "fine"), bench.annotations.requests.map { it.query.name })
            assertEquals(4, events.byPanel[PanelKey("1")]?.size)
        }

    @Test
    fun `tells that alert states can be missing`() =
        runTest {
            val bench = EngineBench(this)
            bench.alerts.states = Outcome.Success(AlertStates(byPanel = emptyMap(), isIncomplete = true))
            val resolved = bench.resolve(dashboard(rowOf(chart("1"))))

            assertEquals(
                listOf(EventNotice.AlertsIncomplete),
                bench.viewer
                    .events(requestOf(resolved))
                    .last()
                    .notices,
            )
        }

    @Test
    fun `reads the events again at each refresh`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard(rowOf(chart("1"))))

            backgroundScope.launch {
                bench.viewer.events(requestOf(resolved, query(OWN), refresh = 1.minutes)).collect {}
            }
            advanceTimeBy(1.minutes + 1.seconds)

            assertEquals(
                listOf(START, START.plusSeconds(60)),
                bench.annotations.requests.map { it.panel.range.end },
            )
        }

    @Test
    fun `a period that is not valid has no events`() =
        runTest {
            val bench = EngineBench(this)
            val resolved = bench.resolve(dashboard(rowOf(chart("1"))))
            val request = requestOf(resolved, query(OWN)).copy(window = TimeWindow(from = "now", to = "now-1h"))

            assertEquals(listOf(DashboardEvents()), bench.viewer.events(request).toList())
        }
}
