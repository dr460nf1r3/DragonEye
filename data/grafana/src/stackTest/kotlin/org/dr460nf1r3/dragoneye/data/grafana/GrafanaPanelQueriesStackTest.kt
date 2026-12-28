package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import java.time.ZoneOffset

private const val HOUR = 3_600_000L

/** Runs the queries of the fixture dashboards as a Viewer, the role with the fewest rights. */
class GrafanaPanelQueriesStackTest {
    private val http = StackHttp(StackUser.VIEWER)
    private val catalog = GrafanaDashboardCatalog(http, ParserThreads())
    private val queries = GrafanaPanelQueries(http, ParserThreads())

    @Test
    fun `each query of the node dashboard gives samples`() =
        runTest {
            val panels = panelsOf("dragoneye-node").filter { it.targets.isNotEmpty() }

            assertTrue("The dashboard has no panel with a query", panels.isNotEmpty())
            panels.forEach { panel ->
                val data = run(panel.targets).value()
                assertEquals(panel.title, panel.targets.map { it.refId }.toSet(), data.frames.map { it.refId }.toSet())
                assertTrue(panel.title, data.numbers().isNotEmpty())
            }
        }

    @Test
    fun `a broken query does not hide the good one`() =
        runTest {
            val data = run(panel("One broken query").targets).value()

            assertEquals(setOf("Good"), data.frames.map { it.refId }.toSet())
            assertEquals(setOf("Broken"), data.errors.keys)
        }

    @Test
    fun `a panel with only a broken query gives the message of Prometheus`() =
        runTest {
            val broken = panel("One broken query").targets.filter { it.refId == "Broken" }

            val error = (run(broken) as Outcome.Failure).error as StackError.QueryFailed

            assertTrue(error.message, "unclosed left parenthesis" in error.message)
        }

    @Test
    fun `NaN is not a missing value, and no data is not an error`() =
        runTest {
            val notNumbers = run(panel("Not a number").targets).value().numbers()

            assertEquals(setOf(Double.NaN), notNumbers.toSet())
            assertEquals(PanelData(emptyList(), emptyMap()), run(panel("No data").targets).value())
        }

    @Test
    fun `a table query gives one table with the labels as columns`() =
        runTest {
            val table = run(panel("Scrape targets").targets).value().frames.single()

            assertEquals(listOf("Time", "__name__", "instance", "job", "Value"), table.fields.map { it.name })
        }

    @Test
    fun `Grafana replaces the interval and the legend`() =
        runTest {
            val query = panel("Stacked CPU").targets.single()

            val fields = run(listOf(query)).value().frames.map { it.fields.last() }

            assertTrue("\$__rate_interval" in query.expression)
            assertTrue("idle" in fields.map { it.displayName })
        }

    @Test
    fun `an expression uses a hidden query, whose own result does not appear`() =
        runTest {
            val base = panel("No data").targets.single()
            val hidden =
                base.copy(expression = "vector(2)", model = JsonObject(base.model + ("hide" to JsonPrimitive(true))))
            val math = JsonObject(mapOf("type" to JsonPrimitive("math")))
            val expression = base.copy(refId = "B", sourceUid = "__expr__", expression = "\$A * 3", model = math)

            val data = run(listOf(hidden, expression)).value()

            assertEquals(setOf("B"), data.frames.map { it.refId }.toSet())
            assertEquals(setOf(6.0), data.numbers().toSet())
        }

    @Test
    fun `an automatic legend has only the labels that differ`() =
        runTest {
            val target = panel("No data").targets.single().copy(expression = "up{job!=''}", legend = "__auto")

            val names = run(listOf(target)).value().frames.map { it.fields.last().displayName }

            assertTrue("The names are $names", """{instance="127.0.0.1:9100", job="node"}""" in names)
        }

    /** Without the offset, the bars of a day would start at midnight in UTC. */
    @Test
    fun `the steps of a day start at midnight in the zone of the request`() =
        runTest {
            val day = Duration.ofDays(1).toMillis()
            val target = panel("No data").targets.single().copy(expression = "vector(1)", minStep = "1d")
            val request = requestFor(listOf(target), length = Duration.ofDays(4)).copy(intervalMilliseconds = day)

            val zones = listOf("UTC", "Asia/Tokyo").map(ZoneId::of)
            val starts =
                zones.map { zone ->
                    val frame =
                        queries
                            .run(TestStack.profile, request.copy(zone = zone))
                            .value()
                            .frames
                            .single()
                    val times = frame.fields.firstNotNullOf { it.column as? Column.Times }
                    times.epochMilliseconds
                        .filterNotNull()
                        .map { Math.floorMod(it, day) / HOUR }
                        .toSet()
                }

            assertEquals(listOf(setOf(0L), setOf(15L)), starts)
        }

    /** The web interface subtracts the buckets in the browser, so its server gives the numbers of Prometheus. */
    @Test
    fun `the buckets of a heatmap query add up to the numbers of Prometheus`() =
        runTest {
            val titles = listOf("Buckets as bars", "Buckets as a table", "Buckets as values", "Buckets as lines")
            titles.forEach { title ->
                val buckets = panel(title, dashboard = "dragoneye-browser").targets.single()
                val plain = buckets.copy(refId = "Plain", format = "time_series")

                val (series, tables) = run(listOf(buckets, plain)).value().frames.partition { it.refId == "Plain" }

                val columns = tables.single().fields.filter { it.column is Column.Numbers }
                assertEquals(columns.map { it.name }, columns.map { it.name }.sortedBy(::limitOf))
                val sums = columns.map { lastNumber(it) }.runningReduce(Double::plus)
                val expected = series.map { it.fields.last() }.associate { it.labels["le"] to lastNumber(it) }
                assertEquals(title, expected, columns.map { it.name }.zip(sums).toMap())
            }
        }

    private fun limitOf(name: String) = if (name == "+Inf") Double.POSITIVE_INFINITY else name.toDouble()

    private fun lastNumber(field: Field): Double = (field.column as Column.Numbers).values.last() ?: Double.NaN

    private suspend fun panel(
        title: String,
        dashboard: String = "dragoneye-panels",
    ) = panelsOf(dashboard).single { it.title == title }

    private suspend fun panelsOf(uid: String): List<Panel> =
        catalog
            .load(TestStack.profile, uid)
            .value()
            .rows
            .flatMap { it.panels }

    private suspend fun run(targets: List<Target>): Outcome<PanelData> =
        queries.run(TestStack.profile, requestFor(targets, length = Duration.ofMinutes(1)))

    private fun requestFor(
        targets: List<Target>,
        length: Duration,
    ): PanelRequest {
        val now = Clock.systemUTC().instant()
        val resolved = targets.map { it.copy(expression = it.expression.withValues()) }
        val range = TimeRange(start = now - length, end = now)
        return PanelRequest(
            targets = resolved,
            range = range,
            intervalMilliseconds = 5_000,
            maxDataPoints = 200,
            zone = ZoneOffset.UTC,
        )
    }

    // The engine has the real interpolation. These are the variables of the fixtures.
    private fun String.withValues() =
        replace(Regex($$"""\$(instance|job)\b"""), ".+").replace(oldValue = "\$top", newValue = "5")

    private fun PanelData.numbers() =
        frames.flatMap { frame -> frame.fields.mapNotNull { it.column as? Column.Numbers } }.flatMap { it.values }
}
