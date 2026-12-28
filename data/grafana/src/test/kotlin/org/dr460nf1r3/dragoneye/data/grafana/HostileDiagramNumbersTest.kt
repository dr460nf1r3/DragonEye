package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

private const val MOST = 1e6
private const val CANVAS =
    """
    {"root": {"elements": [{"type": "ellipse",
      "placement": {"left": 1, "right": 1, "top": 1, "bottom": 1, "width": 1, "height": 1, "rotation": 1},
      "border": {"width": 1, "radius": 1}, "config": {"size": 1},
      "connections": [{"source": {"x": 1, "y": 1}, "target": {"x": 1, "y": 1},
        "size": {"fixed": 1, "min": 1, "max": 1}, "radius": {"fixed": 1, "min": 1, "max": 1},
        "vertices": [{"x": 1, "y": 1}], "sourceOriginal": {"x": 1, "y": 1}, "targetOriginal": {"x": 1, "y": 1}}]}]}}
    """
private const val STYLE =
    """
    {"size": {"fixed": 1, "min": 1, "max": 1}, "opacity": 1, "lineWidth": 1,
      "rotation": {"fixed": 1, "min": 1, "max": 1}, "text": {"fixed": "a"},
      "textConfig": {"fontSize": 1, "offsetX": 1, "offsetY": 1}}
    """
private const val MAP =
    """
    {"view": {"id": "coords", "lat": 1, "lon": 1, "zoom": 1}, "layers": [
      {"type": "markers", "opacity": 1, "config": {"style": $STYLE}},
      {"type": "markers", "config": {"fillOpacity": 1, "size": {"fixed": 1}}},
      {"type": "heatmap", "config": {"weight": {"fixed": 1, "min": 1, "max": 1}, "radius": 1, "blur": 1}},
      {"type": "network", "config": {"arrow": 1, "edgeStyle": $STYLE}}]}
    """
private const val FITTED_MAP = """{"view": {"id": "fit", "zoom": 1, "padding": 1}, "layers": []}"""

/** A dashboard is an address from a server, so a number in it can be anything that JSON permits. */
class HostileDiagramNumbersTest {
    private val hostile =
        listOf("-1", "0", "1e300", "-1e300", "1e-300", "1e999", "-1e999", "\"NaN\"", "\"Infinity\"")

    @Test
    fun `each number of an option is finite and small enough to calculate with`() {
        val panels = listOf("canvas" to CANVAS, "geomap" to MAP, "geomap" to FITTED_MAP)

        val wrong =
            panels.flatMap { (type, options) ->
                val source = json(options)
                source.paths().flatMap { path ->
                    hostile
                        .filterNot { number -> isLimited(contentOf(type, source.with(path, number).toString())) }
                        .map { "$type $path = $it" }
                }
            }

        assertEquals(emptyList<String>(), wrong)
    }

    private fun isLimited(content: Any): Boolean =
        Regex("""(?<==)-?(\d[\d.E+-]*|NaN|Infinity)""")
            .findAll(content.toString())
            .all { it.value.toDouble().run { isFinite() && abs(this) <= MOST } }

    private fun JsonElement.paths(): List<List<String>> =
        when (this) {
            is JsonObject -> entries.flatMap { (name, value) -> value.paths().map { listOf(name) + it } }
            is JsonArray -> flatMapIndexed { index, value -> value.paths().map { listOf("$index") + it } }
            is JsonPrimitive -> if (isString || doubleOrNull == null) emptyList() else listOf(emptyList())
        }

    private fun JsonElement.with(
        path: List<String>,
        number: String,
    ): JsonElement {
        if (path.isEmpty()) return json("""{"value": $number}""").getValue("value")
        val rest = path.drop(1)
        return when (this) {
            is JsonObject -> {
                JsonObject(plus(path.first() to getValue(path.first()).with(rest, number)))
            }

            is JsonArray -> {
                JsonArray(
                    mapIndexed { index, value -> if ("$index" == path.first()) value.with(rest, number) else value },
                )
            }

            is JsonPrimitive -> {
                this
            }
        }
    }
}
