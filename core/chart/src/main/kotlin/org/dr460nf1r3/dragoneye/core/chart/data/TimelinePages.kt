package org.dr460nf1r3.dragoneye.core.chart.data

/**
 * The rows that a dashboard shows. Each row keeps the colours that it has in full screen.
 * Ported from public/app/plugins/panel/state-timeline/hooks.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun TimelineModel.firstPage(rowsPerPage: Int?): TimelineModel =
    if (rowsPerPage == null) this else copy(rows = rows.take(rowsPerPage))

internal fun TimelineModel.pagesOf(rowsPerPage: Int?): Int =
    if (rowsPerPage == null) 1 else (rows.size + rowsPerPage - 1) / rowsPerPage
