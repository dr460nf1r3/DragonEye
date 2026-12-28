package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** Asks the relay of a profile. The [http] only knows the token of the relay, so no login of Grafana goes there. */
public class RelayAlertHistory(
    private val http: RelayHttp,
    private val threads: ParserThreads,
) : AlertHistory {
    override suspend fun find(
        profile: Profile,
        query: HistoryQuery,
    ): Outcome<HistoryPage> {
        val body = RequestContent.Json(Json.encodeToString(query))
        val request = ApiRequest(method = ApiRequest.Method.POST, path = HistoryQuery.PATH, body = body, isRead = true)
        return http.send(profile, request).then { page ->
            threads.parse { page.read(HistoryPage.serializer()) }
        }
    }
}
