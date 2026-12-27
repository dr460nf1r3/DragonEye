package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.chart.sample.wave
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import java.time.ZoneOffset

private const val LOAD = 72.0
private const val SPREAD = 20.0
private val DATA =
    sampleData(
        sampleSeries("web-1", wave(middle = LOAD, height = SPREAD)),
        sampleSeries("web-2", wave(middle = SPREAD, height = SPREAD / 2, shift = 1)),
    )

@PreviewLightDark
@Composable
private fun TimeSeriesPreview() {
    Preview(PanelContent.TimeSeries(SAMPLE_LEGEND))
}

@PreviewLightDark
@Composable
private fun StatPreview() {
    Preview(sampleStat())
}

@PreviewLightDark
@Composable
private fun GaugePreview() {
    Preview(sampleGauge())
}

@PreviewLightDark
@Composable
private fun ZoomableTimeSeriesPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        Surface {
            ZoomableTimeSeries(
                panel = samplePanel(PanelContent.TimeSeries(SAMPLE_LEGEND), FieldOptions(unit = "percent")),
                data = DATA,
                viewport = SAMPLE_RANGE,
                onViewportChange = {},
                zone = ZoneOffset.UTC,
            )
        }
    }
}

@Composable
private fun Preview(content: PanelContent) {
    DragonEyeTheme(isMotionRemoved = false) {
        Surface {
            PanelChart(
                panel = samplePanel(content, SAMPLE_LOAD),
                data = DATA,
                range = SAMPLE_RANGE,
                zone = ZoneOffset.UTC,
            )
        }
    }
}
