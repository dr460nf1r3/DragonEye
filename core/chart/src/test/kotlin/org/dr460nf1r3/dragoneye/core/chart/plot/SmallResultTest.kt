package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.BARS
import org.dr460nf1r3.dragoneye.core.chart.PIE
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.ZoomableChart
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.chart.isZoomable
import org.dr460nf1r3.dragoneye.core.chart.panel.ANY_TOUCH
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Nested
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.ui.state.LocalPanelLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.GraphicsMode

/** A result with nothing or almost nothing in it. An index or a range of its rows would stop the whole dashboard. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SmallResultTest(
    private val name: String,
    private val content: PanelContent,
) {
    @get:Rule
    val compose = createComposeRule()

    private val logger = FakeLogger()

    @Test
    fun `no frame`() = show()

    @Test
    fun `no column`() = show(tableOf())

    @Test
    fun `an empty column`() = show(tableOf("name" to Texts(emptyList()), "a" to Numbers(emptyList())))

    @Test
    fun `one row`() = show(tableOf("name" to Texts(listOf("x")), "a" to Numbers(listOf(1.0))))

    @Test
    fun `one column`() = show(tableOf("a" to Numbers(listOf(1.0, 2.0))))

    @Test
    fun `only missing values`() {
        show(
            tableOf(
                "Time" to Times(listOf(null, null)),
                "name" to Texts(listOf(null, null)),
                "a" to Numbers(listOf(null, null)),
                "b" to Nested(listOf(null, null)),
            ),
        )
    }

    @Test
    fun `joined frames with only missing values`() {
        val frame = tableOf("Time" to Times(listOf(null, null)), "a" to Numbers(listOf(null, null)))
        show(frame, frame.copy(refId = "B"))
    }

    private fun show(vararg frames: Frame) {
        val panel = samplePanel(content, title = name)
        val data = sampleData(*frames)
        compose.setContent {
            Themed {
                CompositionLocalProvider(LocalPanelLogger provides logger) {
                    Column {
                        PanelChart(panel = panel, data = data, modifier = Modifier.height(150.dp), touch = ANY_TOUCH)
                        if (content.isZoomable) {
                            ZoomableChart(
                                panel = panel,
                                data = data,
                                viewport = SAMPLE_RANGE,
                                onViewportChange = {},
                                modifier = Modifier.height(150.dp),
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()

        val shown = compose.onAllNodes(HAS_TEXT).fetchSemanticsNodes().size
        assertTrue("An empty panel says nothing", shown > 0)
        assertEquals(emptyList<String>(), logger.lines)
    }

    companion object {
        private val HAS_TEXT =
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) or
                SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)
        private val CONTENTS =
            Orientation.entries.associate { "bars $it" to BARS.copy(orientation = it) } +
                mapOf(
                    "percent bars" to BARS.copy(stacking = Mode.PERCENT),
                    "coloured bars" to BARS.copy(colorField = "a"),
                    "pie" to PIE.copy(isDonut = true),
                    "calculated pie" to PIE.copy(reduce = reduceWith()),
                    "table" to PanelContent.Table(hasHeader = true, sort = emptyList()),
                )

        @JvmStatic
        @Parameters(name = "{0}")
        fun contents(): List<Array<Any>> = CONTENTS.map { (name, content) -> arrayOf(name, content) }
    }
}
