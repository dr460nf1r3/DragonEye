package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.credential.OidcTokens
import org.dr460nf1r3.dragoneye.core.auth.oidc.OidcServer
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome

/**
 * Ends a login at its server. There is one attempt, after the login is gone from the phone, because a server that does
 * not answer must not keep it there.
 */
internal class Revocation(
    private val server: OidcServer,
    private val scope: CoroutineScope,
    private val logger: Logger,
) {
    suspend fun revoke(session: StoredSession) {
        val tokens = session.credential as? OidcTokens
        val answer = tokens?.let { server.revoke(session.profile, it) }
        if (answer is Outcome.Failure) logger.warn("The server did not revoke the session: ${answer.error}")
    }

    /** For a caller that must not wait for the server. */
    fun revokeLater(session: StoredSession) {
        scope.launch { revoke(session) }
    }
}
