package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions

/** Series of one chart have different colours, unless the dashboard says something else. */
internal fun FieldOptions.withSeriesColors(): FieldOptions = copy(color = color ?: FieldColor("palette-classic", null))
