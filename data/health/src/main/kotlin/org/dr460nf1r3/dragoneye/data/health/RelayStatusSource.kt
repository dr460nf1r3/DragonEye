package org.dr460nf1r3.dragoneye.data.health

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The [http] only knows the token of the relay, so no login of Grafana goes there. */
public class RelayStatusSource(
    private val http: RelayHttp,
) {
    internal suspend fun status(profile: Profile): Outcome<RelayStatus> =
        http.send(profile, ApiRequest(ApiRequest.Method.GET, RelayStatus.PATH)).then { decode<RelayStatus>(it) }
}
