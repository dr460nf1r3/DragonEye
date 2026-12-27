package org.dr460nf1r3.dragoneye.feature.dashboards.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

/** The space between two panels, in both directions. */
internal val PANEL_GAP: Dp = 8.dp

// Grafana has the same height for a unit of its grid, and the panels of a dashboard are made for it.
private val UNIT = 38.dp
private const val LARGEST_SCALE = 1.5f

/** Puts the panels at their places. A text that has the band for itself is as high as it needs. */
@Composable
internal fun PanelBandLayout(
    band: PanelBand,
    modifier: Modifier = Modifier,
    content: @Composable (Panel) -> Unit,
) {
    val unit = UNIT * LocalDensity.current.fontScale.coerceIn(minimumValue = 1f, maximumValue = LARGEST_SCALE)
    val isAsHighAsText = band.columns == 1 && band.panels.all { (panel) -> panel.content is PanelContent.Text }
    Layout(
        content = { band.panels.forEach { placed -> content(placed.panel) } },
        modifier = modifier,
    ) { measurables, constraints ->
        val cells = Cells(columns = band.columns, unit = unit, width = constraints.maxWidth, density = this)
        val placeables =
            measurables.zip(band.panels) { measurable, placed ->
                val width = cells.widthOf(placed)
                val fixed = Constraints.fixed(width, cells.heightOf(placed.height))
                measurable.measure(if (isAsHighAsText) Constraints.fixedWidth(width) else fixed)
            }
        val height = if (isAsHighAsText) placeables.single().height else cells.heightOf(band.height)
        layout(constraints.maxWidth, height) {
            placeables.zip(band.panels).forEach { (placeable, placed) ->
                placeable.placeRelative(x = cells.leftOf(placed.x), y = cells.topOf(placed.y))
            }
        }
    }
}

private class Cells(
    private val columns: Int,
    unit: Dp,
    width: Int,
    density: Density,
) {
    private val gap = with(density) { PANEL_GAP.roundToPx() }
    private val unit = with(density) { unit.roundToPx() }
    private val widthWithGap = width + gap

    fun leftOf(column: Int): Int = widthWithGap * column / columns

    fun topOf(row: Int): Int = unit * row

    fun widthOf(panel: PlacedPanel): Int = leftOf(panel.x + panel.width) - leftOf(panel.x) - gap

    fun heightOf(units: Int): Int = unit * units - gap
}
