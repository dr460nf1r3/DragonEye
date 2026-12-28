package org.dr460nf1r3.dragoneye.core.auth

import org.dr460nf1r3.dragoneye.core.auth.http.GrafanaServer
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.auth.oidc.OidcServer
import org.dr460nf1r3.dragoneye.core.auth.session.BrowserLogin
import org.dr460nf1r3.dragoneye.core.auth.session.DirectLogin
import org.dr460nf1r3.dragoneye.core.auth.session.RelayConnection
import org.dr460nf1r3.dragoneye.core.auth.session.SessionCredentials
import org.dr460nf1r3.dragoneye.core.auth.session.SessionHttp
import org.dr460nf1r3.dragoneye.core.auth.session.SessionVault
import org.dr460nf1r3.dragoneye.core.auth.session.VaultSessions
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.time.Clock

/** The login and the HTTP client that uses it. Create one for each app, because a renewal must not run two times. */
public class Authentication(
    transport: Transport,
    storage: SealedStorage,
    clock: Clock,
    logger: Logger,
) {
    private val vault = SessionVault(storage, logger)
    private val server = OidcServer(transport)

    private val grafana = GrafanaServer(transport)
    private val relay = RelayConnection(vault, transport)

    public val sessions: Sessions =
        VaultSessions(
            vault = vault,
            server = server,
            browserLogin = BrowserLogin(vault = vault, server = server, grafana = grafana, clock = clock),
            directLogin = DirectLogin(vault, grafana),
            logger = logger,
        )
    public val http: AuthenticatedHttp =
        SessionHttp(grafana, SessionCredentials(vault = vault, server = server, clock = clock, logger = logger))
    public val relayTokens: RelayTokens = relay
    public val relayHttp: RelayHttp = relay
}
