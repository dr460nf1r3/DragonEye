package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Prices as candles or bars, and a volume below them. The colours are names or codes, as the dashboard writes them. */
@Serializable
public data class CandlestickContent(
    val legend: LegendOptions,
    val hasPrice: Boolean = true,
    val hasVolume: Boolean = true,
    val isBars: Boolean = false,
    val direction: Direction = Direction.OPEN_TO_CLOSE,
    val up: String = "green",
    val down: String = "red",
    val flat: String = "gray",
    /** A value that the dashboard does not name has a field with the usual name. */
    val fields: Map<Value, String> = emptyMap(),
    val isShowingAllFields: Boolean = false,
) : PanelContent.Plot {
    /** The two values that say whether a price rises. */
    @Serializable
    public enum class Direction { OPEN_TO_CLOSE, CLOSE_TO_CLOSE }

    @Serializable
    public enum class Value { OPEN, HIGH, LOW, CLOSE, VOLUME }
}
