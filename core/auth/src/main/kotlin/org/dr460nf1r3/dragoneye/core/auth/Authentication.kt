package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.dr460nf1r3.dragoneye.core.auth.backup.RelayTokenPart
import org.dr460nf1r3.dragoneye.core.auth.backup.SessionPart
import org.dr460nf1r3.dragoneye.core.auth.http.GrafanaServer
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.auth.oidc.OidcServer
import org.dr460nf1r3.dragoneye.core.auth.session.BrowserLogin
import org.dr460nf1r3.dragoneye.core.auth.session.DirectLogin
import org.dr460nf1r3.dragoneye.core.auth.session.LoginData
import org.dr460nf1r3.dragoneye.core.auth.session.RelayConnection
import org.dr460nf1r3.dragoneye.core.auth.session.Revocation
import org.dr460nf1r3.dragoneye.core.auth.session.SessionCredentials
import org.dr460nf1r3.dragoneye.core.auth.session.SessionHttp
import org.dr460nf1r3.dragoneye.core.auth.session.SessionStream
import org.dr460nf1r3.dragoneye.core.auth.session.SessionUsers
import org.dr460nf1r3.dragoneye.core.auth.session.SessionVault
import org.dr460nf1r3.dragoneye.core.auth.session.VaultSessions
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.model.EndedLogins
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.time.Clock

/**
 * The login and the HTTP client that uses it. Create one for each app, because a renewal must not run two times. The
 * [scope] has the work that nobody waits for.
 */
public class Authentication(
    transport: Transport,
    storage: SealedStorage,
    endedLogins: EndedLogins,
    clock: Clock,
    logger: Logger,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val server = OidcServer(transport)
    private val revocation = Revocation(server, scope, logger)
    private val vault =
        SessionVault(
            storage = storage,
            ended = endedLogins,
            logger = logger,
            onDrop = revocation::revokeLater,
        )

    private val grafana = GrafanaServer(transport)
    private val relay = RelayConnection(vault, transport)
    private val credentials = SessionCredentials(vault = vault, server = server, clock = clock, logger = logger)
    private val users = SessionUsers(vault)

    private val browserLogin = BrowserLogin(vault = vault, server = server, grafana = grafana, clock = clock)

    /** Their sign-out only removes the login. */
    public val sessions: Sessions = sessions { _, removal -> removal() }
    public val http: AuthenticatedHttp = SessionHttp(grafana, credentials, users)
    public val stream: AuthenticatedStream = SessionStream(grafana, credentials, users)
    public val relayTokens: RelayTokens = relay
    public val relayHttp: RelayHttp = relay

    internal val loginData = LoginData(vault)

    /** The logins in a backup, which are the only way of a token out of this module. */
    public val backupParts: Set<ProfilePart<*>> = setOf(SessionPart(vault), RelayTokenPart(vault))

    /** The same sessions, but each sign-out goes through the [ending]. */
    public fun sessions(ending: SessionEnding): Sessions =
        VaultSessions(
            vault = vault,
            revocation = revocation,
            browserLogin = browserLogin,
            directLogin = DirectLogin(vault, grafana),
            ending = ending,
        )
}
