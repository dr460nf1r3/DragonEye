package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.drawscope.DrawScope

/** What a chart draws among its series, for example candles. An equal object has the same drawing. */
internal fun interface PlotMarks {
    /** Has all of its objects before the first frame. */
    fun drawingIn(
        layout: PlotLayout,
        text: PlotText,
    ): DrawScope.() -> Unit

    companion object {
        val NONE = PlotMarks { _, _ -> {} }
    }
}
