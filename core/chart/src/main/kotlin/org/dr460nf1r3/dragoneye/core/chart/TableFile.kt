package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.ShownTable
import org.dr460nf1r3.dragoneye.core.chart.data.TableChoices
import org.dr460nf1r3.dragoneye.core.chart.data.csvLines
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.shownTable
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.panel.logRowsOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import java.io.OutputStream
import java.time.ZoneId
import java.util.Locale

// Without it, Excel reads the file with the old character set of the country.
private const val BYTE_ORDER_MARK = "\uFEFF"

/** Whether the panel is a table, which [tableFile] can write. */
public val PanelContent.isTable: Boolean get() = this is PanelContent.Table || this is LogsTableContent

/**
 * Writes the table that the user sees as a CSV file, with the order and the filters that the [control] has at this
 * moment. The result reads all rows, so never call it on the main thread.
 */
public fun tableFile(
    panel: Panel,
    data: PanelData,
    control: TableControl,
    locale: Locale,
    zone: ZoneId,
): (OutputStream) -> Unit {
    val choices = control.choices
    val place = control.frame
    return { output ->
        val (fields, table) =
            tableOf(panel = panel, data = data, region = Region(locale, zone), choices = choices, place = place)
        output.writer().buffered().apply {
            append(BYTE_ORDER_MARK)
            csvLines(fields, table).forEach(::append)
            flush()
        }
    }
}

private fun tableOf(
    panel: Panel,
    data: PanelData,
    region: Region,
    choices: TableChoices,
    place: Int,
): Pair<List<PanelField>, ShownTable> {
    val refused = RefusedExpressions(data.refusedRegexes)
    val content = panel.content
    return if (content is LogsTableContent) {
        val rows = logRowsOf(panel = panel, content = content, data = data, refused = refused, region = region)
        rows.fields to shownTable(rows.fields, rows.sort, choices)
    } else {
        val fields = panelFields(panel = panel, data = data, region = region, refused = refused).ofFrame(place)
        fields to shownTable(fields, (content as? PanelContent.Table)?.sort.orEmpty(), choices)
    }
}

private fun List<PanelField>.ofFrame(place: Int): List<PanelField> {
    val frames = map { it.frame }.distinctBy(System::identityHashCode)
    val frame = frames.getOrNull(place) ?: frames.firstOrNull()
    return filter { it.frame === frame }
}
