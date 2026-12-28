package org.dr460nf1r3.dragoneye.data.relay

import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccountSource
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The token of the relay says who the user is, so the relay gets no name and no login. */
public class HttpRelayAccountSource(
    private val http: RelayHttp,
) : RelayAccountSource {
    override suspend fun account(profile: Profile): Outcome<RelayAccount> =
        http.read(profile, RelayAccount.PATH, RelayAccount.serializer())
}
