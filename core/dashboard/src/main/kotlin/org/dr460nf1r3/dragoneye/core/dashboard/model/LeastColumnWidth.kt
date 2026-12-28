package org.dr460nf1r3.dragoneye.core.dashboard.model

private const val STATUS_COLUMN = 8
private const val HEATMAP_COLUMN = 4

/** The least width in dp of a sample that has an area of its own. Null for a type in which a pixel is enough. */
public val PanelContent.leastColumnWidth: Int?
    get() =
        STATUS_COLUMN.takeIf { this is StatusHistoryContent }
            ?: HEATMAP_COLUMN.takeIf { this is HeatmapContent && calculation == null }
