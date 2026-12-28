package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class PanelAnswersTest {
    @Test
    fun `the panel shows the result of its transformations`() =
        runTest {
            val bench = EngineBench(this)
            bench.transformer.answer = { Outcome.Success(result(9.0)) }
            val resolved = bench.resolve(dashboard(rowOf(changed("a"), panel("b"))))

            val states = bench.viewer.panels(viewOf(resolved, "a", "b")).last()

            assertEquals(result(9.0), (states.getValue(PanelKey("a")) as PanelState.Ready).data)
            assertEquals(1, bench.transformer.calls.size)
        }

    @Test
    fun `a transformation that fails is the error of its panel`() =
        runTest {
            val bench = EngineBench(this)
            val error = StackError.TransformationFailed("reduce", reason = null)
            bench.transformer.answer = { Outcome.Failure(error) }
            val resolved = bench.resolve(dashboard(rowOf(changed("a"))))

            val states = bench.viewer.panels(viewOf(resolved, "a")).last()

            assertEquals(mapOf(PanelKey("a") to PanelState.Failed(error)), states)
        }

    @Test
    fun `replaces the variables in each text of the options and gives the zone of the panel`() =
        runTest {
            val bench = EngineBench(this)
            val berlin = DashboardZone.Fixed("Europe/Berlin")
            val changed = changed("a").copy(timeZone = berlin)
            val resolved =
                bench
                    .resolve(
                        dashboard(rowOf(changed), variables = listOf(customVariable("job", optionsOf("api", "node")))),
                    )

            bench.viewer.panels(viewOf(resolved, "a")).last()

            val (transformations, zones) = bench.transformer.calls.single()
            val options = parse("""{"names": ["api", "a"], "nested": {"text": "x api"}, "limit": 5, "off": null}""")
            val filter = parse("""{"id": "byRefId", "options": "api"}""")
            assertEquals(listOf(Transformation(id = "sample", options = options, filter = filter)), transformations)
            assertEquals(Zones(panel = ZoneId.of("Europe/Berlin"), device = bench.zone.current()), zones)
        }

    @Test
    fun `loads the tables of places that the transformations name`() =
        runTest {
            val bench = EngineBench(this)
            bench.files.files = mapOf("gazetteer/countries.json" to "[1]", "gazetteer/usa-states.json" to "[2]")
            val lookups =
                listOf("{}", """{"gazetteer": "public/gazetteer/usa-states.json"}""", """{"gazetteer": "gone.json"}""")
                    .map { Transformation(id = "fieldLookup", options = parse(it)) }
            val resolved = bench.resolve(dashboard(rowOf(panel("a").copy(transformations = lookups + lookups))))

            bench.viewer.panels(viewOf(resolved, "a")).last()

            val (_, zones) = bench.transformer.calls.single()
            assertEquals(bench.files.files, zones.tables)
            assertEquals(bench.files.files.keys + "gone.json", bench.files.requests.mapTo(mutableSetOf()) { it.second })
            assertEquals(3, bench.files.requests.size)
        }

    private fun changed(key: String) =
        panel(key).copy(
            transformations =
                listOf(
                    Transformation(
                        id = "sample",
                        options =
                            parse(
                                $$"""
                                {"names": ["$job", "a"], "nested": {"text": "x ${job}"}, "limit": 5, "off": null}
                                """.trimIndent(),
                            ),
                        filter = parse($$"""{"id": "byRefId", "options": "$job"}"""),
                    ),
                ),
        )

    private fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject
}
