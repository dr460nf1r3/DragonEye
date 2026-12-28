package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Align
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension
import org.dr460nf1r3.dragoneye.core.dashboard.model.MapStyle

private val HORIZONTAL = mapOf("left" to Align.START, "start" to Align.START, "right" to Align.END, "end" to Align.END)
private val VERTICAL = mapOf("top" to Align.START, "bottom" to Align.END)

/** Ported from public/app/plugins/panel/geomap/style/types.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun mapStyleOf(style: JsonObject): MapStyle {
    val default = MapStyle()
    val align = style.group("symbolAlign")
    return MapStyle(
        color = style.colorOf("color") ?: default.color,
        size = style.scaleOf("size", default.size) ?: default.size,
        opacity = style.length("opacity") ?: default.opacity,
        lineWidth = style.length("lineWidth") ?: default.lineWidth,
        symbol = style.textOf("symbol")?.takeIf { it.fixed.isNotEmpty() } ?: default.symbol,
        horizontal = HORIZONTAL[align.text("horizontal")] ?: Align.CENTER,
        vertical = VERTICAL[align.text("vertical")] ?: Align.CENTER,
        rotation = angleOf(style.group("rotation")),
        label = mapLabelOf(text = style.textOf("text"), config = style.group("textConfig")),
    )
}

private fun mapLabelOf(
    text: Dimension.Text?,
    config: JsonObject,
): MapStyle.Label? {
    if (text == null || (text.field ?: text.fixed).isEmpty()) return null
    val default = MapStyle.Label(text)
    return default.copy(
        size = config.length("fontSize") ?: default.size,
        horizontal = HORIZONTAL[config.text("textAlign")] ?: Align.CENTER,
        vertical = VERTICAL[config.text("textBaseline")] ?: Align.CENTER,
        right = config.length("offsetX") ?: 0f,
        down = config.length("offsetY") ?: 0f,
    )
}

private fun angleOf(rotation: JsonObject): Dimension.Angle {
    val default = Dimension.Angle()
    return Dimension.Angle(
        fixed = rotation.length("fixed") ?: default.fixed,
        min = rotation.length("min") ?: default.min,
        max = rotation.length("max") ?: default.max,
        isClamped = rotation.text("mode") == "clamped",
        field = rotation.filledText("field"),
    )
}
