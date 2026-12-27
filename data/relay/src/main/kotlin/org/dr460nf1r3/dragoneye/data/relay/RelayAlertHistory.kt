package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.HttpURLConnection
import java.time.format.DateTimeParseException

/** Asks the relay of a profile. The [http] only knows the token of the relay, so no login of Grafana goes there. */
public class RelayAlertHistory(
    private val http: RelayHttp,
) : AlertHistory {
    override suspend fun find(
        profile: Profile,
        query: HistoryQuery,
    ): Outcome<HistoryPage> {
        val body = RequestContent.Json(JSON.encodeToString(query))
        return http.send(profile, ApiRequest(ApiRequest.Method.POST, HistoryQuery.PATH, body = body)).then(::pageOf)
    }

    private fun pageOf(response: ApiResponse): Outcome<HistoryPage> =
        if (response.status == HttpURLConnection.HTTP_BAD_REQUEST) {
            Outcome.Failure(StackError.Server(response.status, reasonIn(response.body)))
        } else {
            read(response.body, HistoryPage.serializer())
        }

    private fun reasonIn(body: String): String? {
        val answer = (read(body, JsonElement.serializer()) as? Outcome.Success)?.value as? JsonObject
        return (answer?.get("message") as? JsonPrimitive)?.contentOrNull
    }

    private fun <T> read(
        body: String,
        format: KSerializer<T>,
    ): Outcome<T> =
        try {
            Outcome.Success(JSON.decodeFromString(format, body))
        } catch (_: SerializationException) {
            NOT_A_PAGE
        } catch (_: DateTimeParseException) {
            NOT_A_PAGE
        }

    private companion object {
        /** A newer relay can send more fields. */
        val JSON = Json { ignoreUnknownKeys = true }
        val NOT_A_PAGE = Outcome.Failure(StackError.Malformed("The relay did not give the expected JSON"))
    }
}
