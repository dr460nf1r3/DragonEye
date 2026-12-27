package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.chart.data.nearestTime
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.math.pan
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.math.zoom
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.chartGestures
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.heightAtMost
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import java.time.ZoneId

private const val ZOOM_STEP = 2.0
private const val PAN_STEP = 0.5
private const val MIDDLE = 0.5
private const val LEGEND_SHARE = 0.4f

/**
 * A time series for a whole screen. Two fingers zoom the time axis, and one finger moves it. A tap shows the values at
 * one time, and a finger that stays before it moves takes the cursor with it. The caller keeps the [viewport] and
 * should load new [data] when it changes.
 */
@Composable
public fun ZoomableTimeSeries(
    panel: Panel,
    data: PanelData,
    viewport: TimeRange,
    onViewportChange: (TimeRange) -> Unit,
    modifier: Modifier = Modifier,
    zone: ZoneId = deviceZone(),
) {
    val region = rememberRegion(zone)
    val model =
        remember(panel, data, region, viewport) {
            timeSeriesModel(panelFields(panel, data, region), viewport.toWindow())
        }
    val description =
        remember(panel, data, region) {
            chartDescription(panel = panel, data = data, locale = region.locale, zone = zone)
        }
    var cursor by remember { mutableStateOf<Long?>(null) }
    val haptic = LocalHapticFeedback.current
    val currentViewport by rememberUpdatedState(viewport)
    val currentChange by rememberUpdatedState(onViewportChange)
    val currentModel by rememberUpdatedState(model)

    fun moveCursor(time: Long?) {
        val next = time?.let { currentModel.nearestTime(it) }
        if (next != null && next != cursor) haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        cursor = next
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = modifier.fillMaxSize(),
    ) {
        PanelNotices(panel, data)
        if (model.series.isEmpty()) {
            PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
        } else {
            TimeSeriesPlot(
                model = model,
                region = region,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .viewportActions(descriptionText(description), { currentViewport }, { currentChange(it) }),
                cursor = { cursor },
                gestures = { frame: PlotFrame ->
                    Modifier.chartGestures(
                        frame = frame,
                        onTransform = { factor, focus, fraction ->
                            currentChange(pan(zoom(currentViewport, factor, focus), fraction))
                        },
                        onCursor = { time -> moveCursor(time) },
                    )
                },
            )
            CursorLegend(
                model = model,
                cursor = cursor,
                region = region,
                modifier = Modifier.heightAtMost(LEGEND_SHARE),
            )
        }
    }
}

// The gestures need two fingers or a drag, so a screen reader or a switch has the same as actions.
@Composable
private fun Modifier.viewportActions(
    description: String,
    viewport: () -> TimeRange,
    onChange: (TimeRange) -> Unit,
): Modifier {
    val actions =
        listOf(
            stringResource(R.string.chart_zoom_in) to { zoom(viewport(), ZOOM_STEP, focus = MIDDLE) },
            stringResource(R.string.chart_zoom_out) to { zoom(viewport(), 1 / ZOOM_STEP, focus = MIDDLE) },
            stringResource(R.string.chart_earlier) to { pan(viewport(), fraction = -PAN_STEP) },
            stringResource(R.string.chart_later) to { pan(viewport(), fraction = PAN_STEP) },
        )
    return semantics {
        contentDescription = description
        customActions =
            actions.map { (label, change) ->
                CustomAccessibilityAction(label) {
                    onChange(change())
                    true
                }
            }
    }
}
