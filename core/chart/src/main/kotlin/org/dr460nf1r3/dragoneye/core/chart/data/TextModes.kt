package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode

/** Grafana leaves out the name of a single value, unless the dashboard has a name for it. */
internal fun TextMode.hasName(
    count: Int,
    isNamed: Boolean,
): Boolean =
    when (this) {
        TextMode.AUTO -> count != 1 || isNamed
        TextMode.VALUE_AND_NAME, TextMode.NAME -> true
        TextMode.VALUE, TextMode.NONE -> false
    }

internal fun TextMode.hasValue(): Boolean =
    when (this) {
        TextMode.AUTO, TextMode.VALUE, TextMode.VALUE_AND_NAME -> true
        TextMode.NAME, TextMode.NONE -> false
    }

internal val ReducedValue.isNamed: Boolean get() = !field.options.displayName.isNullOrEmpty()
