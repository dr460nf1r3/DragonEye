package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Special.Match

private val MATCHES =
    mapOf(
        "null" to Match.NULL,
        "nan" to Match.NAN,
        "null+nan" to Match.NULL_OR_NAN,
        "true" to Match.TRUE,
        "false" to Match.FALSE,
        "empty" to Match.EMPTY,
    )

/** One mapping of Grafana can have several values, and each of them becomes a mapping here. */
internal fun valueMappings(mapping: JsonObject): List<ValueMapping> {
    val options = mapping.group("options")
    val display = displayOf(options.group("result"))
    return when (mapping.text("type")) {
        "value" -> exactMappings(options)
        "range" -> listOf(ValueMapping.Range(from = options.number("from"), to = options.number("to"), display))
        "regex" -> listOfNotNull(options.text("pattern")?.let { ValueMapping.Pattern(it, display) })
        "special" -> listOfNotNull(MATCHES[options.text("match")]?.let { ValueMapping.Special(it, display) })
        else -> emptyList()
    }
}

private fun exactMappings(options: JsonObject) =
    options.keys.sortedBy { options.group(it).whole("index") ?: 0 }.map {
        ValueMapping.Exact(it, displayOf(options.group(it)))
    }

private fun displayOf(result: JsonObject) =
    ValueMapping.Display(text = result.text("text"), color = result.filledText("color"))
