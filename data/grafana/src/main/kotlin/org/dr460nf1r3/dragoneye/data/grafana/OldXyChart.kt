package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.putJsonObject

private const val FIRST_NEW_VERSION = 11.1
private const val SERIES = "series"
private const val MAPPING = "seriesMapping"
private const val DIMENSIONS = "dims"
private const val OPTIONS = "options"
private const val FIELDS = "fieldConfig"
private const val FRAME = "frame"
private const val COLOR = "pointColor"
private const val SIZE = "pointSize"
private const val FIELD = "field"
private const val FIXED = "fixed"
private const val AUTO = "auto"
private const val MANUAL = "manual"
private val LEADING_NUMBER = Regex("""^[0-9]+(\.[0-9]+)?""")

/**
 * An XY chart with the options of Grafana 13. Before Grafana 11.1, a series named its fields without a matcher, and it
 * had the colour and the size that are now options of a field.
 * Ported from public/app/plugins/panel/xychart/migrations.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun withNewXyOptions(panel: JsonObject): JsonObject {
    val options = panel.group(OPTIONS)
    val isOld = panel.text("type") in XY_CHART_TYPES && isOld(panel.text("pluginVersion").orEmpty(), options)
    val changed = if (isOld) mapOf(OPTIONS to newOptions(options), FIELDS to newFields(panel)) else null
    return if (changed == null) panel else JsonObject(panel + changed)
}

// Current options can also be without a version, so then the options themselves say how old they are.
private fun isOld(
    version: String,
    options: JsonObject,
): Boolean =
    if (version.isEmpty()) {
        DIMENSIONS in options || MAPPING in options ||
            options.groups(SERIES).any { it["x"] is JsonPrimitive || it["y"] is JsonPrimitive }
    } else {
        LEADING_NUMBER.find(version)?.run { value.toDouble() < FIRST_NEW_VERSION } == true
    }

private fun newOptions(options: JsonObject): JsonObject {
    val isAuto = options.text(MAPPING) == AUTO
    val shared = options.group(DIMENSIONS).whole(FRAME) ?: 0
    val old = oldSeries(options)
    val series =
        old.mapIndexed { index, entry ->
            val unnamed = old.take(index).count { it.whole(FRAME) == null }
            newSeries(entry, entry.whole(FRAME) ?: if (options.text(MAPPING) == MANUAL) unnamed else shared)
        }
    val changes = mapOf("mapping" to JsonPrimitive(if (isAuto) AUTO else MANUAL), SERIES to JsonArray(series))
    return JsonObject(options - DIMENSIONS - MAPPING + changes)
}

// Each series gets the shared field of the horizontal axis. With an automatic mapping there is only one.
private fun oldSeries(options: JsonObject): List<JsonObject> {
    val shared = options.group(DIMENSIONS)["x"]?.let { mapOf("x" to it) }.orEmpty()
    val series = if (options.text(MAPPING) == AUTO) listOf(JsonObject(emptyMap())) else options.groups(SERIES)
    return series.map { JsonObject(shared + it) }
}

private fun newSeries(
    old: JsonObject,
    frame: Int,
) = buildJsonObject {
    putMatcher(FRAME, matcher("byIndex", JsonPrimitive(frame)))
    putMatcher("x", axisMatcher(old.text("x")))
    putMatcher("y", axisMatcher(old.text("y")))
    old.group(COLOR).filledText(FIELD)?.let { putMatcher("color", nameMatcher(it)) }
    old.group(SIZE).filledText(FIELD)?.let { putMatcher("size", nameMatcher(it)) }
}

private fun JsonObjectBuilder.putMatcher(
    field: String,
    matcher: JsonObject,
) {
    putJsonObject(field) { put(key = "matcher", element = matcher) }
}

private fun matcher(
    id: String,
    options: JsonElement,
) = JsonObject(mapOf("id" to JsonPrimitive(id), OPTIONS to options))

private fun nameMatcher(name: String) = matcher("byName", JsonPrimitive(name))

private fun axisMatcher(name: String?) =
    if (name == null) matcher("byType", JsonPrimitive("number")) else nameMatcher(name)

// The colour and the size of a series become overrides, but the user could already have one for the same field.
private fun newFields(panel: JsonObject): JsonObject {
    val fields = panel.group(FIELDS)
    val custom = fields.group("defaults").group("custom")
    val overrides =
        oldSeries(panel.group(OPTIONS)).fold(fields.groups("overrides")) { all, old ->
            overridesOf(old, custom).fold(all) { some, override ->
                if (some.any(override::isIn)) some else some + override.json
            }
        }
    return JsonObject(fields + ("overrides" to JsonArray(overrides)))
}

private fun overridesOf(
    series: JsonObject,
    custom: JsonObject,
): List<NewOverride> {
    val color = series.group(COLOR)
    val size = series.group(SIZE)
    val y = axisMatcher(series.text("y"))
    val sizeField = size.filledText(FIELD)
    val fixedColor =
        color.filledText(FIXED)?.takeIf {
            FIELD !in color && it != custom.group(COLOR).text(FIXED)
        }

    fun sizeOverride(
        name: String,
        matcher: JsonObject,
    ): NewOverride? =
        size.number(name)?.takeIf { it != 0.0 && it != custom.group(SIZE).number(name) }?.let {
            NewOverride(matcher = matcher, property = "custom.$SIZE.$name", value = JsonPrimitive(it))
        }

    val sizes =
        if (sizeField == null) {
            listOf(sizeOverride(FIXED, y))
        } else {
            nameMatcher(sizeField).let { listOf(sizeOverride("min", it), sizeOverride("max", it)) }
        }
    val colorOverride =
        fixedColor?.let { name ->
            NewOverride(
                matcher = y,
                property = "color",
                value = JsonObject(mapOf("mode" to JsonPrimitive(FIXED), "fixedColor" to JsonPrimitive(name))),
            )
        }
    return listOfNotNull(colorOverride) + sizes.filterNotNull()
}
