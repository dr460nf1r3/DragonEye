package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapFigure
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapLayer
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.canvas.metric
import org.dr460nf1r3.dragoneye.testing.screens.ResultReads
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import java.time.ZoneOffset

private const val ROWS = 20_000

/** A large result must not stop the screen, whatever the type of the diagram is. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class DiagramThreadTest(
    private val type: String,
) {
    @get:Rule
    val compose = createComposeRule()

    private val reads = ResultReads(compose, calculating = "Calculating the chart")
    private val panel = panelOf(CONTENTS.getValue(type))
    private var data by mutableStateOf(dataOf(largeFrame()), referentialEqualityPolicy())
    private val files = SampleFiles()
    private val input get() = DiagramInput(panel = panel, data = data, zone = ZoneOffset.UTC, files = files)

    @After
    fun finish() {
        reads.finish()
    }

    @Test
    fun `the main thread does not read the result in a dashboard`() =
        reads.assertNoWork(refresh = { data = dataOf(largeFrame()) }) {
            Column(Modifier.size(360.dp)) { PanelDiagram(input) }
        }

    @Test
    fun `the main thread does not read the result in full screen`() =
        reads.assertNoWork(refresh = { data = dataOf(largeFrame()) }) { LargePanelDiagram(input) }

    private fun largeFrame(): Frame {
        val texts = { name: String, text: (Int) -> String -> fieldOf(name, Texts(reads.valuesOf(ROWS, text))) }
        val numbers = { name: String, number: (Int) -> Double -> fieldOf(name, Numbers(reads.valuesOf(ROWS, number))) }
        val fields =
            when (type) {
                "NodeGraphContent" -> {
                    listOf(texts("id") { "$it" }, texts("title") { "Node $it" }, numbers("mainstat") { it.toDouble() })
                }

                "CanvasContent" -> {
                    listOf(numbers("level") { it.toDouble() })
                }

                "GeomapContent" -> {
                    listOf(numbers("lat") { it % 160 - 80.0 }, numbers("lon") { it % 359 - 179.0 })
                }

                "FlameGraphContent" -> {
                    listOf(
                        numbers("level") { if (it == 0) 0.0 else 1.0 },
                        numbers("value") { if (it == 0) ROWS.toDouble() else 1.0 },
                        numbers("self") { 1.0 },
                        texts("label") { "call $it" },
                    )
                }

                else -> {
                    listOf(
                        texts("spanID") { "$it" },
                        texts("parentSpanID") { if (it == 0) "" else "0" },
                        texts("operationName") { "span $it" },
                        fieldOf("startTime", Times(reads.valuesOf(ROWS) { 1_000L + it })),
                        numbers("duration") { 1.0 },
                    )
                }
            }
        return Frame(refId = "A", name = null, fields = fields)
    }

    companion object {
        private val CONTENTS: Map<String, PanelContent> =
            listOf(
                NodeGraphContent(),
                CanvasContent(listOf(metric(name = "Tank", field = "level"))),
                GeomapContent(listOf(MapLayer("Places", MapFigure.Markers(MapStyle())))),
                FlameGraphContent(),
                TracesContent,
            ).associateBy { it.javaClass.simpleName }

        @JvmStatic
        @Parameters(name = "{0}")
        fun types(): List<Array<Any>> {
            val all =
                PanelContent.Diagram::class.java.permittedSubclasses
                    .orEmpty()
                    .map { it.simpleName }
            check(CONTENTS.keys.containsAll(all)) { "Add ${all - CONTENTS.keys} to this test." }
            return CONTENTS.keys.map { arrayOf(it) }
        }
    }
}
