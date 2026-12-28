package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Direction
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value

/** The `options` of a candlestick panel. */
internal fun candlestickOf(options: JsonObject): CandlestickContent {
    val mode = options.text("mode")
    val colors = options.group("colors")
    val fields = options.group("fields")
    val standard = CandlestickContent(PanelContentParser.legendOf(options))
    return standard.copy(
        hasPrice = mode != "volume",
        hasVolume = mode != "candles",
        isBars = options.text("candleStyle") == "ohlcbars",
        direction =
            if (options.text("colorStrategy") == "close-close") Direction.CLOSE_TO_CLOSE else Direction.OPEN_TO_CLOSE,
        up = colors.filledText("up") ?: standard.up,
        down = colors.filledText("down") ?: standard.down,
        flat = colors.filledText("flat") ?: standard.flat,
        fields =
            Value.entries
                .mapNotNull { value -> fields.filledText(value.name.lowercase())?.let { value to it } }
                .toMap(),
        isShowingAllFields = options.flag("includeAllFields") == true,
    )
}
