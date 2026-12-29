package org.dr460nf1r3.dragoneye.core.transform

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private const val OR = '|'

/**
 * Whether a step changes a frame. An unknown matcher and one without options find all frames.
 * Ported from packages/grafana-data/src/transformations/matchers/refIdMatcher.ts and
 * packages/grafana-data/src/transformations/matchers/nameMatcher.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun frameFilterOf(config: JsonObject?): (Frame) -> Boolean {
    val pattern = config.text("options").orEmpty()
    val id = if (pattern.isEmpty()) null else config.text("id")
    return when (id) {
        "byRefId" -> refIdFilterOf(pattern)
        "byName" -> nameFilterOf(pattern)
        else -> { _ -> true }
    }
}

private fun JsonObject?.text(name: String): String? = (this?.get(name) as? JsonPrimitive)?.contentOrNull

private fun refIdFilterOf(pattern: String): (Frame) -> Boolean {
    val regex = if (pattern.startsWith('/')) regexOf(pattern) else null
    val refIds = pattern.split(OR).toSet() + pattern
    return { frame -> regex?.finds(frame.refId) ?: (frame.refId in refIds) }
}

private fun nameFilterOf(pattern: String): (Frame) -> Boolean {
    val regex = regexOf(pattern)
    return { frame -> regex.finds(frame.name.orEmpty()) }
}
