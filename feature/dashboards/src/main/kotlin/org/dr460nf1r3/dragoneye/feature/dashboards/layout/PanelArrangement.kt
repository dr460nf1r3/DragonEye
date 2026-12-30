package org.dr460nf1r3.dragoneye.feature.dashboards.layout

/** How the panels of a row use the width of the screen. */
internal enum class PanelArrangement {
    /** One panel in each row, also for two numbers, because a value or the font needs the whole width. */
    NARROW,

    /** One panel in each row, or two numbers. */
    ONE_COLUMN,

    TWO_COLUMNS,

    /** The places of Grafana. */
    GRID,
}
