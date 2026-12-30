package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The same JSON with another value at the [path]. A null of the [change] removes the key. */
internal fun JsonElement.changed(
    path: List<String>,
    change: (JsonElement) -> JsonElement?,
): JsonElement {
    val key = path.first()
    val rest = path.drop(1)
    return when (this) {
        is JsonObject -> {
            val old = this[key] ?: JsonPrimitive("")
            val new = if (rest.isEmpty()) change(old) else old.changed(rest, change)
            JsonObject(if (new == null) this - key else this + (key to new))
        }

        is JsonArray -> {
            JsonArray(
                mapIndexed { index, old ->
                    when {
                        "$index" != key -> old
                        rest.isEmpty() -> checkNotNull(change(old))
                        else -> old.changed(rest, change)
                    }
                },
            )
        }

        is JsonPrimitive -> {
            error("Nothing is below $this")
        }
    }
}
