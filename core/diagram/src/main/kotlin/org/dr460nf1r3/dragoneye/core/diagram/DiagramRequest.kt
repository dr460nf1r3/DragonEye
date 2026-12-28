package org.dr460nf1r3.dragoneye.core.diagram

import android.content.res.Resources
import androidx.compose.ui.unit.DpSize
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.chart.mark.shownFrames
import java.util.Locale

/** All that the picture of a panel depends on. The calculation is long, so an equal request does not repeat it. */
internal data class DiagramRequest(
    val input: DiagramInput,
    val locale: Locale,
    val space: DpSize,
    val words: Resources,
) {
    val frames: List<ShownFrame> by lazy {
        shownFrames(panel = input.panel, data = input.data, locale = locale, zone = input.zone)
    }
}
