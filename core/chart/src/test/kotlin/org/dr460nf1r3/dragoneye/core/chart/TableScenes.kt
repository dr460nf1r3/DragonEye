package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_THRESHOLDS
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.wave
import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private val HOSTS = listOf("web-1", "web-2", "db-1", "backup")
private val LOAD = FieldOptions(unit = "percent", decimals = 1, thresholds = SAMPLE_THRESHOLDS)

/** The tables that have a series, links or a table of their own in a row. */
internal val TABLE_SCENES: Map<String, PanelScene> =
    mapOf(
        "table_trends" to trendTable(),
        "table_nested" to nestedTable(),
        "table_links" to linkTable(),
        "table_error" to
            trendTable().run { copy(data = data.copy(errors = mapOf("B" to "parse error: unexpected end of input"))) },
    )

private fun trendTable(): PanelScene {
    val trends =
        listOf(41.0, 74.0, 96.0).mapIndexed { index, middle ->
            val values = wave(middle = middle, height = 12.0 - index * 4, shift = index)
            listOf(sampleSeries("Value", values).copy(value = values.last()))
        }
    val runbook = DataLink(title = "Runbook", url = "https://docs.example/\${__data.fields.Host}")
    val dashboard =
        DataLink(title = "Disks of \${__value.text}", url = "https://stack.example/d/disk?var-host=\${__value.raw}")
    return tableScene(
        tableOf(
            "Host" to Column.Texts(HOSTS),
            "CPU" to Column.Nested(trends + listOf(null)),
            "Help" to Column.Texts(HOSTS),
        ),
        "Host" to FieldOptions(links = listOf(dashboard)),
        "CPU" to LOAD,
        "Help" to FieldOptions(links = listOf(runbook), cell = CellStyle(look = Look.Links)),
    )
}

private fun linkTable(): PanelScene {
    val links =
        listOf(
            DataLink(title = "Runbook", url = "https://docs.example/\${__value.raw}"),
            DataLink(title = "Call", url = "tel:\${__value.raw}"),
            DataLink(title = "Ticket", url = "\${__data.fields.ticket}"),
        )
    return tableScene(
        tableOf("Host" to Column.Texts(HOSTS), "Used" to Column.Numbers(listOf(41.0, 22.5, 74.2, null))),
        "Host" to FieldOptions(links = links),
        "Used" to FieldOptions(links = links.drop(1), cell = CellStyle(look = Look.Links)),
    )
}

private fun nestedTable(): PanelScene {
    val disks =
        listOf(listOf(41.0, 96.1), listOf(22.5, 63.0), listOf(74.2, 12.0)).map { used ->
            listOf(
                tableOf("Mount point" to Column.Texts(listOf("/", "/srv/media")), "Used" to Column.Numbers(used)),
            )
        }
    return tableScene(
        tableOf(
            "Host" to Column.Texts(HOSTS),
            "Disks" to Column.Numbers(listOf(2.0, 2.0, 2.0, 0.0)),
            ROW_TABLES to Column.Nested(disks + listOf(null)),
        ),
        "Used" to LOAD.copy(cell = CellStyle(look = Look.ColoredBackground())),
    )
}

private fun tableScene(
    frame: Frame,
    vararg options: Pair<String, FieldOptions>,
): PanelScene {
    val rules = options.map { (name, own) -> FieldRules.Override(FieldRules.Matcher.ByName(name), own) }
    val content = PanelContent.Table(hasHeader = true, sort = emptyList())
    return PanelScene(samplePanel(content, title = "Hosts", overrides = rules), sampleData(frame))
}
