package org.dr460nf1r3.dragoneye.core.dashboard.model

// The query type of the Loki plugin for the values of a field that Loki finds in the lines. No other plugin has it.
private const val FIELD_VALUES = "2"

/**
 * Whether a variable has values out of log lines. They get into titles, queries and labels, and the device must not
 * store a part of a log line. So nothing of such a dashboard may be stored: no snapshot, no choice and no widget.
 */
public val Dashboard.hasLineVariables: Boolean
    get() =
        (variables + rows.flatMap { it.variables })
            .any { it is Variable.Query && it.queryFields["type"] == FIELD_VALUES }
