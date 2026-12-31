package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.HOURLY
import org.dr460nf1r3.dragoneye.core.chart.OUTAGE
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.TimelinePlot
import org.dr460nf1r3.dragoneye.core.chart.plot.PlotInput
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.timelineModel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val WINDOW = SAMPLE_RANGE.toWindow()

/** The events arrive after the data, and the plot must not move then. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class EventSpaceTest {
    @get:Rule
    val compose = createComposeRule()

    private var marks by mutableStateOf<EventMarks?>(null)
    private var bottom = 0f

    @Test
    fun `a time series keeps its height when its events arrive`() {
        val model = timeSeriesModel(inputOf(HOURLY).fields, WINDOW)
        compose.setContent {
            Themed {
                Box(Modifier.size(width = 340.dp, height = 200.dp)) {
                    TimeSeriesPlot(
                        model = model,
                        labels = TimePlaceLabels(ENGLISH_UTC),
                        events = marks,
                        input = { frame ->
                            bottom = frame.area.bottom
                            Modifier
                        },
                    )
                }
            }
        }

        assertKeepsItsHeight()
    }

    @Test
    fun `a state timeline keeps its height when its events arrive`() {
        val content = OUTAGE.panel.content as PanelContent.StateTimeline
        val model = timelineModel(inputOf(OUTAGE), content)
        compose.setContent {
            Themed {
                Box(Modifier.size(width = 340.dp, height = 200.dp)) {
                    TimelinePlot(
                        model = model,
                        style = content.style,
                        region = ENGLISH_UTC,
                        marks = marks,
                        input = { frame ->
                            bottom = frame.area.bottom
                            Modifier
                        },
                    )
                }
            }
        }

        assertKeepsItsHeight()
    }

    private fun assertKeepsItsHeight() {
        val before = bottomWith(marksOf())
        val onlyAnnotations = marksOf(*SAMPLE_EVENTS.filterIsInstance<ChartEvent.Annotation>().toTypedArray())

        assertEquals("annotations", before, bottomWith(onlyAnnotations))
        assertTrue("Without events the plot is higher", bottomWith(null) > before)
        assertEquals("annotations and alerts", before, bottomWith(marksOf(*SAMPLE_EVENTS.toTypedArray())))
    }

    private fun bottomWith(shown: EventMarks?): Float {
        marks = shown
        compose.waitForIdle()
        return bottom
    }

    private fun marksOf(vararg events: ChartEvent) = eventMarks(events.toList())

    private fun inputOf(scene: PanelScene) =
        PlotInput(StableList(panelFields(scene.panel, scene.data, ENGLISH_UTC)), WINDOW, ENGLISH_UTC)
}
