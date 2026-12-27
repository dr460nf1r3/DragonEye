package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.Serializable

/** The answer of `/api/ds/query`, with one result for each reference ID. */
@Serializable
internal data class QueryAnswer(
    val results: Map<String, Result>? = null,
) {
    @Serializable
    data class Result(
        val status: Int = 0,
        val error: String? = null,
        val frames: List<FrameJson> = emptyList(),
    )
}
