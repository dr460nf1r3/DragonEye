package org.dr460nf1r3.dragoneye.core.transform

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset

/**
 * Some cases are ported from packages/grafana-data/src/transformations/transformDataFrame.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class StepPipelineTest {
    @Serializable
    private data class Suffix(
        val text: String = "+",
    )

    private val pipeline =
        StepPipeline(
            readers =
                mapOf(
                    "suffix" to stepWith<Suffix> { frames, _ -> frames.map { it.copy(name = it.name + text) } },
                    "drop" to StepReader { Step { _, _ -> emptyList() } },
                    "double" to StepReader { Step { frames, _ -> frames + frames } },
                    "fail" to StepReader { Step { _, _ -> throw TransformationProblem("no time field") } },
                    "stop" to StepReader { Step { _, _ -> throw TooManyRowsProblem() } },
                ),
            maxRows = 6,
        )

    @Test
    fun `runs the steps in their order with their options`() {
        val steps = listOf(step("suffix", options = """{"text": "1", "other": true}"""), step("suffix"))

        assertEquals(listOf("a1+", "b1+", "c1+"), namesAfter(steps))
        assertEquals(listOf("a", "b", "c"), namesAfter(emptyList()))
    }

    @Test
    fun `a filtered step leaves the other frames at their place`() {
        val cases =
            mapOf(
                """{"id": "byRefId", "options": "B"}""" to listOf("a", "c", "b+"),
                """{"id": "byRefId", "options": "A"}""" to listOf("a+", "b", "c"),
                """{"id": "byRefId", "options": "A|C"}""" to listOf("a+", "b", "c+"),
                """{"id": "byRefId", "options": "/^(?:A|C)$/"}""" to listOf("a+", "b", "c+"),
                """{"id": "byRefId", "options": "/[/"}""" to listOf("a", "b", "c"),
                """{"id": "byName", "options": "/b|c/"}""" to listOf("a", "b+", "c+"),
                """{"id": "byRefId", "options": ""}""" to listOf("a+", "b+", "c+"),
                """{"id": "smoke", "options": "A"}""" to listOf("a+", "b+", "c+"),
            )

        cases.forEach { (filter, expected) ->
            assertEquals(filter, expected, namesAfter(listOf(step("suffix", filter = filter))))
        }
        assertEquals(
            listOf("b", "c"),
            namesAfter(listOf(step("drop", filter = """{"id": "byRefId", "options": "A"}"""))),
        )
    }

    @Test
    fun `an unknown step leaves the data as it is and names itself`() {
        val steps = listOf(step("suffix"), step("spatial"), step("smoothing"), step("spatial"))

        val expected = DATA.copy(unsupportedTransformations = listOf("spatial", "smoothing"))
        assertEquals(Outcome.Success(expected), pipeline.transform(DATA, steps, ZONES))
    }

    @Test
    fun `a step that fails stops the panel and names itself`() {
        val failed = StackError.TransformationFailed(id = "fail", reason = "no time field")

        assertEquals(Outcome.Failure(failed), pipeline.transform(DATA, listOf(step("fail"), step("suffix")), ZONES))
        val unreadable = pipeline.transform(DATA, listOf(step("suffix", options = """{"text": []}""")), ZONES)
        assertEquals("suffix", ((unreadable as Outcome.Failure).error as StackError.TransformationFailed).id)
    }

    @Test
    fun `a result with too many rows is an error`() {
        val once = pipeline.transform(DATA, listOf(step("double")), ZONES)
        val twice = pipeline.transform(DATA, listOf(step("double"), step("double")), ZONES)

        assertEquals(6, (once as Outcome.Success).value.frames.size)
        assertEquals(Outcome.Failure(StackError.TooManyRows(6)), twice)
        assertEquals(twice, pipeline.transform(DATA, listOf(step("stop")), ZONES))
    }

    private fun namesAfter(steps: List<Transformation>): List<String?> =
        (pipeline.transform(DATA, steps, ZONES) as Outcome.Success).value.frames.map { it.name }

    private fun step(
        id: String,
        options: String = "{}",
        filter: String? = null,
    ) = Transformation(id = id, options = parse(options), filter = filter?.let(::parse))

    private fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private companion object {
        val ZONES = Zones(panel = ZoneOffset.UTC, device = ZoneOffset.UTC)
        val DATA =
            PanelData(
                frames =
                    listOf("a", "b", "c").map { name ->
                        val value =
                            Field(
                                name = "v",
                                labels = emptyMap(),
                                displayName = null,
                                column = Column.Numbers(listOf(1.0)),
                            )
                        Frame(refId = name.uppercase(), name = name, fields = listOf(value))
                    },
                errors = emptyMap(),
            )
    }
}
