package org.dr460nf1r3.dragoneye.data.grafana

/** The most panels and rows that the app reads of a dashboard. Android needs memory for each one. */
internal const val MOST_PANELS = 2_000

/** Counts the panels and the rows of one dashboard. The first ones get a place, in the order of the screen. */
internal class PanelBudget {
    private var room = MOST_PANELS

    /** True if the dashboard has a panel or a row without a place. */
    var isExceeded: Boolean = false
        private set

    /** True if there is a place for one more panel or row. */
    fun take(): Boolean {
        if (room == 0) isExceeded = true else room -= 1
        return !isExceeded
    }
}
