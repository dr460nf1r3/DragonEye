package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.frameFilterOf
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * Keeps the results of some queries.
 * Ported from packages/grafana-data/src/transformations/transformers/filterByRefId.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class RefIdOptions(
    val include: String = "",
    val exclude: String = "",
)

internal val FILTER_BY_REF_ID: StepReader =
    stepWith<RefIdOptions> { frames, _ -> frames.selected(include = include.matcher(), exclude = exclude.matcher()) }

private fun String.matcher(): ((Frame) -> Boolean)? =
    ifEmpty { null }?.let { refIds ->
        frameFilterOf(
            buildJsonObject {
                put(key = "id", value = "byRefId")
                put(key = "options", value = refIds)
            },
        )
    }
