package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import java.time.Instant

internal const val ANNOTATIONS_PATH: String = "/api/annotations"
private val STATE_COLORS =
    mapOf(
        "pending" to "yellow",
        "alerting" to "red",
        "ok" to "green",
        "normal" to "green",
        "no_data" to "gray",
        "nodata" to "gray",
    )

/**
 * An annotation of Grafana. The answer also has the e-mail address and the picture of the author, which the app does
 * not read. The color of an alert state is ported from `packages/scenes/src/querying/layers/annotations/utils.ts` of
 * Grafana Scenes 9.3.0 (Apache-2.0).
 */
@Serializable
internal data class WireAnnotation(
    private val id: Long = 0,
    private val dashboardUID: String? = null,
    private val panelId: Long = 0,
    private val time: Long = 0,
    private val timeEnd: Long = 0,
    private val text: String = "",
    private val tags: List<String>? = null,
    private val login: String = "",
    private val newState: String = "",
) {
    fun toAnnotation(query: AnnotationQuery): ChartEvent.Annotation =
        ChartEvent.Annotation(
            start = Instant.ofEpochMilli(time),
            end = Instant.ofEpochMilli(timeEnd).takeIf { timeEnd > time },
            text = text,
            tags = tags.orEmpty(),
            color = STATE_COLORS[newState.lowercase()] ?: query.color,
            id = id.takeIf { it > 0 },
            dashboardUid = dashboardUID?.takeIf { it.isNotEmpty() },
            panelId = panelId.takeIf { it > 0 },
            author = login.takeIf { it.isNotEmpty() },
        )
}
