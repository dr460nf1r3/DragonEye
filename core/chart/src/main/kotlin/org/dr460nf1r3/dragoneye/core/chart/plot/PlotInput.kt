package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList

/** The result of a panel with everything that its drawing needs. The [window] is null without a time range. */
@Immutable
internal data class PlotInput(
    val fields: StableList<PanelField>,
    val window: LongRange?,
    val region: Region,
)
