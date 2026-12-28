package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelTile

/** The place of a type that has no drawing yet. */
internal class TileDrawing(
    private val typeName: String,
) : PlotDrawing {
    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        PanelTile(typeName, modifier)
    }
}
