package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueAlignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent

private const val FILL_OPACITY = 70

/** How the blocks of a timeline look. The [columnWidth] is null for blocks that last until the next state. */
internal data class TimelineStyle(
    val rowHeight: Double,
    val columnWidth: Double?,
    val valueVisibility: ValueVisibility,
    val valueAlignment: ValueAlignment,
)

internal val StateTimeline.style: TimelineStyle
    get() =
        TimelineStyle(
            rowHeight = rowHeight,
            columnWidth = null,
            valueVisibility = valueVisibility,
            valueAlignment = valueAlignment,
        )

internal val StatusHistoryContent.style: TimelineStyle
    get() =
        TimelineStyle(
            rowHeight = rowHeight,
            columnWidth = columnWidth,
            valueVisibility = valueVisibility,
            valueAlignment = ValueAlignment.CENTER,
        )

/** The defaults of Grafana for the colour, the fill and the line of a block. */
internal fun FieldOptions.withBlocks(lineWidth: Int): FieldOptions {
    val style = graph ?: GraphStyle()
    return copy(
        color = color ?: FieldColor(PALETTE, null),
        graph =
            style.copy(
                lineWidth = style.lineWidth ?: lineWidth,
                fillOpacity = style.fillOpacity ?: FILL_OPACITY,
            ),
    )
}
