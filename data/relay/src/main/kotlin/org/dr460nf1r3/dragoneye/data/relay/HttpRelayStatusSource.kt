package org.dr460nf1r3.dragoneye.data.relay

import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.health.RelayStatusSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The [http] only knows the token of the relay, so no login of Grafana goes there. */
public class HttpRelayStatusSource(
    private val http: RelayHttp,
) : RelayStatusSource {
    override suspend fun status(profile: Profile): Outcome<RelayStatus> =
        http.read(profile, RelayStatus.PATH, RelayStatus.serializer())
}
