package org.dr460nf1r3.dragoneye.core.chart.data

/** The [points] of a series in the order of their rows, and what the chart says about all of its rows. */
internal data class XyPoints(
    val series: XySeries,
    val style: XyStyle,
    val points: List<XyPoint>,
    val total: Int,
    val extents: List<FieldExtent>,
    /** The same points for the vertical axis. */
    val line: ChartSeries,
) {
    /** The mark of the legend. A field with colours has many, and the one of its highest value stands for them. */
    val markColor: ChartColor
        get() {
            val highest =
                series.color?.let { field -> points.maxByOrNull { field.numberAt(it.row) ?: Double.NEGATIVE_INFINITY } }
            return highest?.color ?: series.ownColor
        }
}
