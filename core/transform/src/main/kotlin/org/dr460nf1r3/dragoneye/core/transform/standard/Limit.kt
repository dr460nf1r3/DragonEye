package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val DEFAULT_LIMIT = 10

/** The options of the transformation `limit`. The limit can be a number or a text. */
@Serializable
internal data class Limit(
    val limitField: JsonPrimitive = JsonPrimitive(DEFAULT_LIMIT),
)

/**
 * Keeps the first rows, or the last ones if the limit is negative. A limit that is not a number keeps all rows.
 * Ported from packages/grafana-data/src/transformations/transformers/limit.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val LIMIT =
    stepWith<Limit> { frames, _ ->
        val limit = leadingInteger(limitField.content)
        if (limit == null) frames else frames.map { it.limitedTo(limit) }
    }

private fun Frame.limitedTo(limit: Long): Frame =
    when {
        limit >= rows || -limit >= rows -> this
        limit >= 0 -> rowsAt(IntArray(limit.toInt()) { it })
        else -> rowsAt(IntArray(-limit.toInt()) { rows + limit.toInt() + it })
    }
