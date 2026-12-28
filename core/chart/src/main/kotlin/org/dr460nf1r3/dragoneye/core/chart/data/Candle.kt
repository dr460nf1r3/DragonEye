package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value

/** One period of a candlestick chart. */
internal data class Candle(
    val time: Long,
    val price: Price?,
    val volume: Double?,
    val direction: Direction,
) {
    data class Price(
        val open: Double,
        val high: Double,
        val low: Double,
        val close: Double,
    ) {
        /** An unchanged price is also not falling. */
        val isFalling: Boolean get() = close < open
    }

    enum class Direction { UP, DOWN, FLAT }
}

internal fun Candle.valueOf(value: Value): Double? =
    when (value) {
        Value.OPEN -> price?.open
        Value.HIGH -> price?.high
        Value.LOW -> price?.low
        Value.CLOSE -> price?.close
        Value.VOLUME -> volume
    }

/**
 * At most about [count] candles for the same time. Each group of neighbours becomes one candle that has the first open
 * value, the last close value and the highest and lowest ones of its members. The groups do not depend on the visible
 * part, so they stay the same when it moves.
 */
internal fun List<Candle>.combined(count: Int): List<Candle> {
    val length = (size + count - 1) / count
    return if (length <= 1) this else chunked(length) { it.toOne() }
}

private fun List<Candle>.toOne(): Candle {
    val prices = mapNotNull { it.price }
    return first().copy(
        price =
            if (prices.isEmpty()) {
                null
            } else {
                Candle.Price(
                    open = prices.first().open,
                    high = prices.maxOf { it.high },
                    low = prices.minOf { it.low },
                    close = prices.last().close,
                )
            },
        volume = mapNotNull { it.volume }.maxOrNull(),
        direction =
            prices.lastOrNull()?.run { if (close < prices.first().open) Candle.Direction.DOWN else Candle.Direction.UP }
                ?: last().direction,
    )
}
