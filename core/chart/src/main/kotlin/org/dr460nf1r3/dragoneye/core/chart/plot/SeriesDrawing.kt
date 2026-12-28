package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions

/** A drawing of series in the colours of the palette, whose axis the user can move and zoom. */
internal interface SeriesDrawing : PlotDrawing {
    override val isZoomable: Boolean get() = true

    override fun completed(options: FieldOptions): FieldOptions = options.withSeriesColors()
}
