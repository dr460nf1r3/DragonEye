package org.dr460nf1r3.dragoneye.core.chart.data

private const val DEFAULT_OPACITY = 50
private const val PERCENT = 100f

/** The [model] has the values for the axes. The panel draws the [candles] in place of their series. */
internal class SeenCandles(
    val candles: List<Candle>,
    val step: Long?,
    val model: TimeSeriesModel,
    /** One of the series of the prices. */
    val price: ChartSeries?,
    val volume: ChartSeries?,
) {
    /** From 0 to 1. The dashboard gives it in percent. */
    val volumeOpacity: Float get() = (volume?.run { style.fillOpacity.takeIf { it > 0 } } ?: DEFAULT_OPACITY) / PERCENT
}
