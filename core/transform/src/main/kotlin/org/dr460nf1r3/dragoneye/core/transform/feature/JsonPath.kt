package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val INDEX_GROUP = 1
private const val QUOTE_GROUP = 2
private const val QUOTED_GROUP = 3

// An index in brackets, a name in quotes and brackets, or a name between dots.
private val PART =
    Regex("""[^.\[\]]+|\[(?:(-?[0-9]+)|(["'])((?:(?!\2)[^\\]|\\.)*?)\2)\]|(?=(?:\.|\[\])(?:\.|\[\]|$))""")
private val ESCAPED = Regex("""\\(\\)?""")

/** A path such as `a.b[0]["c d"]`. It has the form that the function `get` of the library Lodash reads. */
internal class JsonPath(
    private val path: String,
) {
    private val parts = PART.findAll(path).map(::nameOf).toList()

    /** The value at the path, or null if there is none. A name of the first level can have dots in it. */
    fun find(root: JsonElement): JsonElement? {
        val direct = (root as? JsonObject)?.get(path)
        val found = direct ?: parts.fold(root as JsonElement?) { value, name -> value?.child(name) }
        return found.takeIf { it != JsonNull }
    }

    private fun nameOf(match: MatchResult): String {
        val groups = match.groupValues
        val isQuoted = groups[QUOTE_GROUP].isNotEmpty()
        return if (isQuoted) {
            ESCAPED.replace(groups[QUOTED_GROUP], replacement = "$1")
        } else {
            groups[INDEX_GROUP].ifEmpty {
                match.value
            }
        }
    }

    private fun JsonElement.child(name: String): JsonElement? =
        when (this) {
            is JsonObject -> get(name)
            is JsonArray -> name.toIntOrNull()?.let(::getOrNull)
            is JsonPrimitive -> null
        }
}
