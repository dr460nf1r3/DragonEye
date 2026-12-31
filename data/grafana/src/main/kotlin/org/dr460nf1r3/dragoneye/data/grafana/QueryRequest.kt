package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** Set [isRead] only if none of the [queries] can write, because the client can send a read again. */
internal fun queryRequest(
    queries: List<JsonObject>,
    range: TimeRange,
    isRead: Boolean,
): ApiRequest {
    val body =
        JsonObject(
            mapOf(
                "queries" to JsonArray(queries),
                "from" to JsonPrimitive(range.start.toEpochMilli().toString()),
                "to" to JsonPrimitive(range.end.toEpochMilli().toString()),
            ),
        )
    return ApiRequest(
        method = ApiRequest.Method.POST,
        path = "/api/ds/query",
        body = RequestContent.Json(body.toString()),
        isRead = isRead,
    )
}

/** The fields of each query that the app sets itself. They replace the ones of a stored query. */
internal fun ownFields(
    refId: String,
    sourceUid: String,
    intervalMilliseconds: Long,
    maxDataPoints: Int,
): Map<String, JsonElement> =
    mapOf(
        "refId" to JsonPrimitive(refId),
        "datasource" to JsonObject(mapOf("uid" to JsonPrimitive(sourceUid))),
        "intervalMs" to JsonPrimitive(intervalMilliseconds),
        "maxDataPoints" to JsonPrimitive(maxDataPoints),
    )
