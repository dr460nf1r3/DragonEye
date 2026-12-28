package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText

/** The colour that the value itself has, or null if it only has the one of its field. */
internal val DisplayText.color: ChartColor?
    get() = severity?.let { ChartColor.Meaning(it) } ?: ramp?.let { ChartColor.Ramp(style = it, share = share) }
