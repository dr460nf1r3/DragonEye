package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look

// The layout cannot place an element that is much wider.
private const val WIDEST_COLUMN = 2_000

internal const val MEASURED_ROWS = 50

/**
 * A column with its rows and with one text for each calculation of its [footer]. Two columns are only equal if they are
 * the same object, because a comparison would calculate each of the [cells].
 */
internal class TableColumn(
    header: Header,
    style: CellStyle,
    val ranges: List<GaugeRange>,
    val kind: Kind,
    val cells: List<TableCell>,
    val footer: List<FooterValue>,
) {
    /** The [sorting] is null if another column gives the order of the rows. */
    data class Header(
        val title: String,
        val sorting: Sorting?,
    )

    enum class Sorting { ASCENDING, DESCENDING }

    enum class Kind {
        /** Each cell has the tables of its row. */
        TABLES,

        /** Texts without a number, so a cell without its end is still true. */
        TEXTS,
        VALUES,
    }

    val title: String = header.title
    val sorting: Sorting? = header.sorting
    val hasTables: Boolean get() = kind == Kind.TABLES
    val look: Look = style.look ?: Look.Plain
    val alignment: Alignment = style.alignment ?: Alignment.AUTO

    /** The numbers of a gauge are always after its bar. */
    val footerAlignment: Alignment = if (look is Look.Gauge) Alignment.RIGHT else alignment

    /** The text of the header, which the dashboard can hide. */
    val name: String = if (style.isHeaderHidden == true || hasTables) "" else title
    val width: Int? = style.width?.takeIf { it > 0 }?.coerceAtMost(WIDEST_COLUMN)
    val minWidth: Int? = style.minWidth?.coerceAtMost(WIDEST_COLUMN)
    val isWrapped: Boolean = style.isWrapped == true

    /** A list only knows the rows that are visible, but all rows need the same width. */
    fun longestText(): String =
        cells
            .take(MEASURED_ROWS)
            .map(::shownText)
            .maxByOrNull(String::length)
            .orEmpty()

    fun shownText(cell: TableCell): String =
        if (look == Look.Links) cell.links.joinToString { it.shownTitle } else cell.display.text
}
