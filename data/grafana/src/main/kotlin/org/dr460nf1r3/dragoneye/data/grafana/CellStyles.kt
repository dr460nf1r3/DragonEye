package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode

private val ALIGNMENTS =
    mapOf(
        "auto" to CellStyle.Alignment.AUTO,
        "left" to CellStyle.Alignment.LEFT,
        "center" to CellStyle.Alignment.CENTER,
        "right" to CellStyle.Alignment.RIGHT,
    )

// A column had one option for the type and the mode of its cells in older versions.
private val OLD_LOOKS =
    mapOf(
        "color-text" to Look.ColoredText,
        "color-background" to Look.ColoredBackground(isGradient = true),
        "color-background-solid" to Look.ColoredBackground(),
        "basic" to Look.Gauge(DisplayMode.BASIC, ValueMode.TEXT),
        "gradient-gauge" to Look.Gauge(DisplayMode.GRADIENT, ValueMode.TEXT),
        "lcd-gauge" to Look.Gauge(DisplayMode.LCD, ValueMode.TEXT),
    )

/** Null if the object `custom` of a field has no option of a table. */
internal fun cellStyle(custom: JsonObject): CellStyle? {
    val cell = custom.group("cellOptions")
    val style =
        CellStyle(
            look = custom.filledText("displayMode")?.let { OLD_LOOKS[it] ?: Look.Plain } ?: lookOf(cell),
            alignment = ALIGNMENTS[custom.text("align")],
            width = custom.whole("width"),
            minWidth = custom.whole("minWidth"),
            isHeaderHidden = custom.flag("hideHeader"),
            isWrapped = custom.flag("wrapText") ?: cell.flag("wrapText"),
            isFilterable = custom.flag("filterable"),
            footer = custom.group("footer").takeIf { "reducers" in it }?.let(::footerOf),
        )
    return style.takeUnless { it == CellStyle() }
}

private fun lookOf(cell: JsonObject): Look? =
    cell.text("type")?.let { type ->
        when (type) {
            "color-text" -> {
                Look.ColoredText
            }

            "color-background" -> {
                Look.ColoredBackground(
                    isGradient = cell.text("mode") != "basic",
                    isWholeRow = cell.flag("applyToRow") == true,
                )
            }

            "gauge" -> {
                Look.Gauge(
                    displayMode = barDisplayMode(cell.text("mode")),
                    valueMode = barValueMode(cell.text("valueDisplayMode")) ?: ValueMode.TEXT,
                )
            }

            "pill" -> {
                Look.Pill
            }

            "sparkline" -> {
                Look.Sparkline(isValueHidden = cell.flag("hideValue") == true)
            }

            "data-links" -> {
                Look.Links
            }

            else -> {
                Look.Plain
            }
        }
    }

private fun footerOf(footer: JsonObject) = footer.texts("reducers").mapNotNull(::calculationOf)
