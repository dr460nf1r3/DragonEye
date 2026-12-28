package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension

private const val FIXED = "fixed"
private const val FIELD = "field"
private const val MOST = 1e6
private const val NO_COLOR = "grey"

/** Null without this color in the options, which is not the same as a color without a value. */
internal fun JsonObject.colorOf(name: String): Dimension.Color? {
    if (name !in this) return null
    val color = group(name)
    val fixed = color.filledText(FIXED) ?: filledText(name) ?: NO_COLOR
    return Dimension.Color(fixed = fixed, field = color.filledText(FIELD))
}

/** Null without this text in the options. A text only reads its field if its mode says so. */
internal fun JsonObject.textOf(name: String): Dimension.Text? {
    if (name !in this) return null
    val text = group(name)
    val hasField = text.filledText("mode").let { it != null && it != FIXED }
    return Dimension.Text(
        fixed = text.text(FIXED).orEmpty(),
        field = if (hasField) text.text(FIELD).orEmpty() else null,
    )
}

/** Null without this size in the options. */
internal fun JsonObject.scaleOf(
    name: String,
    default: Dimension.Scale,
): Dimension.Scale? {
    if (name !in this) return null
    val scale = group(name)
    return Dimension.Scale(
        fixed = scale.length(FIXED) ?: default.fixed,
        min = scale.length("min") ?: default.min,
        max = scale.length("max") ?: default.max,
        field = scale.filledText(FIELD),
    )
}

/** No option needs a larger number, and a calculation with this one stays finite. */
internal fun JsonObject.limited(name: String): Double? =
    number(name)?.takeUnless(Double::isNaN)?.coerceIn(minimumValue = -MOST, maximumValue = MOST)

internal fun JsonObject.length(name: String): Float? = limited(name)?.toFloat()
