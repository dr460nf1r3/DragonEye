package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import java.time.ZoneOffset

internal val COMPACT = DpSize(width = 360.dp, height = 220.dp)
internal val EXPANDED = DpSize(width = 760.dp, height = 320.dp)

/** Compares the panel with its reference image. */
internal fun capturePanel(
    name: String,
    panel: Panel,
    data: PanelData,
    size: DpSize = COMPACT,
) {
    capture(name, size) {
        PanelChart(panel = panel, data = data, modifier = Modifier, range = SAMPLE_RANGE, zone = ZoneOffset.UTC)
    }
}

internal fun capture(
    name: String,
    size: DpSize,
    content: @Composable () -> Unit,
) {
    captureRoboImage("src/test/screenshots/$name.png") {
        DragonEyeTheme(isMotionRemoved = false) {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                Surface { Box(Modifier.width(size.width).height(size.height).padding(12.dp)) { content() } }
            }
        }
    }
}
