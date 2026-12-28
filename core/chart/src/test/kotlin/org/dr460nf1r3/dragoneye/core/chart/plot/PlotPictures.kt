package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import java.time.ZoneOffset

/** The size of a panel over the whole width of a phone, and the size of one in the grid of a wide window. */
internal const val ON_PHONE = "w400dp-h244dp-notnight-xhdpi"
internal const val ON_PHONE_DARK = "w400dp-h244dp-night-xhdpi"
internal const val IN_GRID = "w440dp-h300dp-notnight-xhdpi"

internal fun smallPicture(
    name: String,
    scene: PanelScene,
) {
    picture(name) { Box(Modifier.padding(12.dp).fillMaxSize()) { SmallChart(scene) } }
}

@Composable
internal fun SmallChart(scene: PanelScene) {
    PanelChart(panel = scene.panel, data = scene.data, range = SAMPLE_RANGE, zone = ZoneOffset.UTC)
}
