package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** One query that is not a part of a dashboard. */
public data class FreeQuery(
    val source: DataSource,
    /** The query as Grafana expects it for the type of the [source], without the reference to a data source. */
    val model: JsonObject,
    val range: TimeRange,
    val intervalMilliseconds: Long,
    val maxDataPoints: Int,
) {
    init {
        require(source.hasFreeQueries) { "A query for the type ${source.type} can contain a web address" }
    }
}
