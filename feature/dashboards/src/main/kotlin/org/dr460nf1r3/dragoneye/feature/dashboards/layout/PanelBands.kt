package org.dr460nf1r3.dragoneye.feature.dashboards.layout

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode

private const val GRID_COLUMNS = 24
private const val HALF_GRID = GRID_COLUMNS / 2
private const val NUMBER_HEIGHT = 3
private const val LOWEST_VALUE = 4

// Four bars, each with its name above it. Nobody knows their number before the query.
private const val LOWEST_BARS = 7
private const val LOWEST_CHART = 7
private const val HIGHEST = 14

/** The panels in the order in which a person reads them in Grafana. */
internal fun bandsOf(
    panels: List<Panel>,
    arrangement: PanelArrangement,
): List<PanelBand> {
    val ordered = panels.sortedWith(compareBy({ it.grid.y }, { it.grid.x }))
    return when (arrangement) {
        PanelArrangement.NARROW -> ordered.map { bandOf(it) }
        PanelArrangement.ONE_COLUMN -> pairs(ordered) { it.isNumber }
        PanelArrangement.TWO_COLUMNS -> pairs(ordered) { it.isNarrow }
        PanelArrangement.GRID -> gridBands(ordered)
    }
}

private fun pairs(
    panels: List<Panel>,
    isHalf: (Panel) -> Boolean,
): List<PanelBand> {
    val bands = mutableListOf<PanelBand>()
    var left: Panel? = null
    panels.forEach { panel ->
        val waiting = left
        when {
            waiting != null && isHalf(panel) -> {
                bands += bandOf(waiting, panel)
                left = null
            }

            isHalf(panel) -> {
                left = panel
            }

            else -> {
                bands += listOfNotNull(waiting, panel).map { bandOf(it) }
                left = null
            }
        }
    }
    return bands + listOfNotNull(left).map { bandOf(it) }
}

// A band ends where no panel crosses the line, so each panel keeps its place next to the others.
private fun gridBands(panels: List<Panel>): List<PanelBand> {
    val groups = mutableListOf<MutableList<Panel>>()
    var bottom = 0
    panels.forEach { panel ->
        if (groups.isEmpty() || panel.grid.y >= bottom) groups += mutableListOf<Panel>()
        groups.last() += panel
        bottom = bottom.coerceAtLeast(panel.grid.y + panel.grid.height)
    }
    return groups.map { group ->
        val top = group.first().grid.y
        PanelBand(
            columns = GRID_COLUMNS,
            panels =
                group.map { panel ->
                    val grid = panel.grid
                    PlacedPanel(panel = panel, x = grid.x, y = grid.y - top, width = grid.width, height = grid.height)
                },
        )
    }
}

private fun bandOf(vararg panels: Panel): PanelBand {
    val hasOnlyNumbers = panels.all { it.isNumber }
    val height = if (hasOnlyNumbers) NUMBER_HEIGHT else panels.maxOf { it.readableHeight }
    return PanelBand(
        columns = panels.size,
        panels =
            panels.mapIndexed { index, panel ->
                PlacedPanel(panel = panel, x = index, y = 0, width = 1, height = height)
            },
        hasOnlyNumbers = hasOnlyNumbers,
    )
}

// The options decide, because the height must not wait for the query. One query can still return several values, which
// the card then lists. A name and a change together need more lines than a low card has.
private val Panel.isNumber: Boolean
    get() =
        with(content as? PanelContent.Stat ?: return false) {
            val hasNameAndChange = textMode == TextMode.VALUE_AND_NAME && percentChange != null
            targets.size <= 1 && !reduce.isShowingAllValues && !hasNameAndChange
        }

private val Panel.isNarrow: Boolean get() = grid.width <= HALF_GRID

// The grid is for a wide screen. On a phone, a low chart is not readable and a high table hides all other panels.
private val Panel.readableHeight: Int get() = grid.height.coerceIn(minimumValue = lowestHeight, maximumValue = HIGHEST)

private val Panel.lowestHeight: Int
    get() =
        when (content) {
            is PanelContent.Stat,
            is PanelContent.Gauge,
            is PanelContent.Unsupported,
            -> {
                LOWEST_VALUE
            }

            is PanelContent.BarGauge -> {
                LOWEST_BARS
            }

            is PanelContent.Chart,
            is PanelContent.Diagram,
            is PanelContent.Listing,
            is PanelContent.Text,
            -> {
                LOWEST_CHART
            }
        }
