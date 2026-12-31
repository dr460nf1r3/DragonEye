package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.runtime.Immutable

/** The values above the chart. */
internal sealed interface ChartValues {
    data class Single(
        val line: StatLine,
    ) : ChartValues

    data class Grid(
        val step: WidgetText,
        val rows: List<Row>,
    ) : ChartValues {
        val columns: Int get() = rows.first().cells.size
        val shown: Int get() = rows.sumOf { row -> row.cells.count { it.line != null } }
    }

    @Immutable
    data class Row(
        val cells: List<Cell>,
    )

    /** A value with its name below it. In the last place, it can be the number of the others. */
    data class Cell(
        val text: String,
        val name: String? = null,
        /** The place of the line in the panel, or null for the number of the others. */
        val line: Int? = null,
    )
}
