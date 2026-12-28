package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent.Units

private val LAYOUTS = mapOf("force" to NodeGraphContent.Layout.FORCE, "grid" to NodeGraphContent.Layout.GRID)

internal fun nodeGraphOf(options: JsonObject): NodeGraphContent {
    val nodes = options.group("nodes")
    return NodeGraphContent(
        layout = LAYOUTS[options.text("layoutAlgorithm")] ?: NodeGraphContent.Layout.LAYERED,
        nodes = unitsOf(nodes),
        edges = unitsOf(options.group("edges")),
        arcColors =
            nodes
                .groups("arcs")
                .associate { it.text("field").orEmpty() to it.text("color").orEmpty() }
                .filter { (field, color) -> field.isNotEmpty() && color.isNotEmpty() },
    )
}

private fun unitsOf(values: JsonObject) =
    Units(main = values.filledText("mainStatUnit"), secondary = values.filledText("secondaryStatUnit"))
