package org.dr460nf1r3.dragoneye.core.query.console

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

/** What the console shows. A link into the console is one of these, so it needs no other type. */
@Serializable
public data class ConsoleQuery(
    val expression: String = "",
    val mode: Mode = Mode.TABLE,
    /** The period of the graph. The table has the values at its end. */
    val window: TimeWindow = TimeWindow(from = "now-1h", to = "now"),
) {
    @Serializable
    public enum class Mode {
        /** An instant query. */
        TABLE,

        /** A range query. */
        GRAPH,
    }
}
