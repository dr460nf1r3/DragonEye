package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleTimes
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.imageColors
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/** Four samples, one each hour, with the values 10 to 40. */
internal val HOURLY =
    PanelScene(
        samplePanel(PanelContent.TimeSeries(SAMPLE_LEGEND), title = "Queue"),
        sampleData(sampleSeries("queue", List(4) { 10.0 * (it + 1) }, step = Duration.ofHours(1))),
    )

/** Up at 09:00, down at 10:00 and up again at 11:00. */
internal val OUTAGE =
    PanelScene(
        samplePanel(SAMPLE_TIMELINE, title = "Jobs"),
        sampleData(
            Frame(
                refId = "A",
                name = null,
                fields =
                    listOf(
                        sampleTimes(size = 4, step = Duration.ofHours(1)),
                        sampleField("backup", Column.Texts(listOf("Up", "Down", "Up", "Up"))),
                    ),
            ),
        ),
    )

internal val OUTAGE_HISTORY = OUTAGE.copy(panel = samplePanel(StatusHistoryContent(SAMPLE_LEGEND), title = "Checks"))

/**
 * A zoomable chart on the screen, with the time that the caller would keep. It has no ripple, because the sparks of a
 * ripple are at another place in each image. The chart has its results at once, unless it [isCalculating] them on
 * another thread as the app does.
 */
internal class ShownChart(
    private val compose: ComposeContentTestRule,
    scene: PanelScene,
    canAdd: Boolean = false,
    events: List<ChartEvent>? = null,
    isCalculating: Boolean = false,
) {
    val added = mutableListOf<Pair<Instant, Instant?>>()
    val shownEvents = mutableListOf<List<ChartEvent>>()
    val haptics = FeltHaptics()
    var viewport by mutableStateOf(SAMPLE_RANGE)
    val length: Duration get() = Duration.between(viewport.start, viewport.end)
    private val actions =
        EventActions(
            onShow = { shownEvents += it },
            onAdd = { start: Instant, end: Instant? -> added += start to end }.takeIf { canAdd },
        )
    val node = compose.onNodeWithContentDescription("${scene.panel.title}. ", substring = true)

    init {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true, colors = imageColors()) {
                CompositionLocalProvider(
                    LocalHapticFeedback provides haptics,
                    LocalInspectionMode provides !isCalculating,
                    LocalRippleConfiguration provides null,
                ) {
                    Surface {
                        ZoomableChart(
                            panel = scene.panel,
                            data = scene.data,
                            viewport = viewport,
                            onViewportChange = { viewport = it },
                            modifier = Modifier.padding(12.dp),
                            zone = ZoneOffset.UTC,
                            events = events?.let(::StableList),
                            eventActions = actions,
                        )
                    }
                }
            }
        }
    }

    fun actions(): List<String> = node.fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }

    fun description(): String = node.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()

    fun perform(label: String) {
        val actions = node.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions.single { it.label == label }.action() }
        compose.waitForIdle()
    }
}

internal fun minutes(
    from: Long,
    to: Long,
) = TimeRange(start = SAMPLE_START + Duration.ofMinutes(from), end = SAMPLE_START + Duration.ofMinutes(to))
