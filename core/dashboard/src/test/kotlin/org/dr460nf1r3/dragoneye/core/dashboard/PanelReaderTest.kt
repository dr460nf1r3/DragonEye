package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SharedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.queryVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.logFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PanelReaderTest {
    private val TestScope.bench get() = EngineBench(this)

    @Test
    fun `runs only the query of the panel and leaves the snapshot of the dashboard alone`() =
        runTest {
            val bench = bench
            bench.catalog.dashboards +=
                dashboard(rowOf(panel("a", expression = "up"), panel("b", expression = "down")), isStarred = true)
            bench.panels.answer = { Outcome.Success(result(3.0)) }

            val reading = bench.reader.read(SAMPLE_PROFILE, "node", PanelKey("b"))

            val value = checkNotNull((reading as Outcome.Success).value)
            assertEquals(PanelKey("b") to result(3.0), value.panel.key to value.data)
            assertEquals(
                listOf("down"),
                bench.panels.requests
                    .flatMap { it.targets }
                    .map { it.expression },
            )
            assertNull(bench.snapshot())
        }

    @Test
    fun `another window replaces the one of the dashboard in the query and in the view`() =
        runTest {
            val bench = bench
            bench.catalog.dashboards += dashboard(rowOf(panel("a", expression = "up")))
            bench.panels.answer = { Outcome.Success(result(3.0)) }
            val window = TimeWindow(from = "now-6h", to = "now-5h")

            bench.reader.read(profile = SAMPLE_PROFILE, uid = "node", panel = PanelKey("a"), window = window)
            val list = bench.reader.panels(SAMPLE_PROFILE, "node", window = window)

            val range = periodOf(start = START.minusSeconds(21_600), end = START.minusSeconds(18_000))
            assertEquals(listOf(range), bench.panels.requests.map { it.range })
            assertEquals(window, (list as Outcome.Success).value.view.window)
        }

    @Test
    fun `a panel that the dashboard lost is not found`() =
        runTest {
            val bench = bench
            bench.catalog.dashboards += dashboard(rowOf(panel("a")))

            assertEquals(
                Outcome.Failure(StackError.NotFound),
                bench.reader.read(SAMPLE_PROFILE, "node", PanelKey("b")),
            )
        }

    /** The queries are the ones of the snapshot, so one test for each reason is enough. */
    @Test
    fun `gives no part of a log line or a span to a surface`() =
        runTest {
            val lines = target("{job=\"node\"}").copy(loki = LokiOptions(maxLines = 1))
            val panels =
                mapOf(
                    "lines" to lines,
                    "parser" to lines.copy(expression = "sum by (msg) (rate({job=\"node\"} | json [5m]))"),
                    "variable" to lines.copy(expression = "sum by (msg) (rate({job=\"node\"} \$stages [5m]))"),
                    "traces" to target("0af7651916cd43dd").copy(sourceType = "tempo"),
                    "copy of lines" to
                        target("").copy(shared = SharedPanel(id = "lines", hasTransformations = false)),
                    "unknown" to target("up").copy(sourceType = null),
                    "wrong type" to target("{job=\"node\"}"),
                    "numbers" to lines.copy(expression = "sum by (job) (rate({job=\"node\"} [5m]))"),
                )
            val bench = bench
            bench.catalog.dashboards +=
                dashboard(
                    rowOf(
                        *panels.map { (key, target) -> panel(key).copy(targets = listOf(target)) }.toTypedArray(),
                        panel("spans").copy(content = TracesContent),
                    ),
                    variables =
                        listOf(
                            Variable.Textbox(name = "stages", label = null, isHidden = false, saved = chosen("| json")),
                        ),
                )
            bench.panels.answer = { request ->
                val isLine =
                    request.targets
                        .single()
                        .expression
                        .startsWith("{")
                Outcome.Success(if (isLine) PanelData(listOf(logFrame("secret" to 1)), emptyMap()) else result(1.0))
            }
            val reader = bench.reader

            val stored =
                (panels.keys + "spans").filter {
                    reader.read(SAMPLE_PROFILE, "node", PanelKey(it)) != Outcome.Success(null)
                }
            val listed = (reader.panels(SAMPLE_PROFILE, "node") as Outcome.Success).value.panels

            assertEquals(listOf("numbers"), stored)
            assertEquals(
                "Only the answer shows that the type is wrong",
                listOf("wrong type", "numbers"),
                listed.filterNot { it.refusal == ListedPanel.Refusal.CONFIDENTIAL }.map { it.panel.key.value },
            )
        }

    /** The values without the transformation can look correct. */
    @Test
    fun `lists each panel with a transformation that the app does not have`() =
        runTest {
            val bench = bench
            bench.transformer.missing += "spatial"
            val known = Transformation(id = "reduce", options = JsonObject(emptyMap()))
            val source = panel("source").copy(transformations = listOf(known.copy(id = "spatial")))
            val panels =
                listOf(
                    source,
                    panel("known").copy(transformations = listOf(known)),
                    showing("result", source, hasTransformations = true),
                    showing("data", source, hasTransformations = false),
                    showing(
                        "copy of result",
                        showing("result", source, hasTransformations = true),
                        hasTransformations = false,
                    ),
                    showing("circle", panel("circle"), hasTransformations = true),
                )
            bench.catalog.dashboards += dashboard(rowOf(*panels.toTypedArray()))

            val listed = (bench.reader.panels(SAMPLE_PROFILE, "node") as Outcome.Success).value.panels

            assertEquals(
                listOf("source", "result", "copy of result"),
                listed.filter { it.refusal == ListedPanel.Refusal.TRANSFORMATION }.map { it.panel.key.value },
            )
        }

    private fun showing(
        key: String,
        source: Panel,
        hasTransformations: Boolean,
    ): Panel {
        val shared = SharedPanel(id = source.key.value, hasTransformations = hasTransformations)
        return panel(key).copy(targets = listOf(target("").copy(shared = shared)))
    }

    @Test
    fun `gives nothing of a dashboard whose variable has values from log lines`() =
        runTest {
            val bench = bench
            val field = queryVariable("user", query = "").copy(queryFields = mapOf("type" to "2", "label" to "user"))
            bench.catalog.dashboards +=
                dashboard(rowOf(panel("a").copy(targets = listOf(target("up")))), variables = listOf(field))
            val reader = bench.reader

            assertEquals(Outcome.Success(null), reader.read(SAMPLE_PROFILE, "node", PanelKey("a")))
            val listed = (reader.panels(SAMPLE_PROFILE, "node") as Outcome.Success).value.panels
            assertEquals(listOf(ListedPanel.Refusal.CONFIDENTIAL), listed.map { it.refusal })
        }

    @Test
    fun `gives an outage and not an old snapshot`() =
        runTest {
            val bench = bench
            bench.catalog.error = StackError.Unreachable

            assertEquals(Outcome.Failure(StackError.Unreachable), bench.reader.panels(SAMPLE_PROFILE, "node"))
        }
}
