package org.dr460nf1r3.dragoneye.core.auth.backup

import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.auth.session.SessionVault
import org.dr460nf1r3.dragoneye.core.auth.session.StoredSession
import org.dr460nf1r3.dragoneye.core.auth.session.isFor
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The way of a session into a backup. A login that waits for its browser belongs to this process and stays here. */
internal class SessionPart(
    private val vault: SessionVault,
) : ProfilePart<SessionContent> {
    override val name: String = "sessions"
    override val isLogin: Boolean = true
    override val format: KSerializer<SessionContent> = SessionContent.serializer()

    override fun isValid(
        profile: Profile,
        content: SessionContent,
    ): Boolean = content.credential.run { isFor(profile.login) && isSendable() }

    override suspend fun read(profile: Profile): Outcome<SessionContent?> =
        vault.read().then { logins ->
            Outcome.Success(logins.sessions[profile.id]?.takeIf { it.isFor(profile) }?.toContent())
        }

    override suspend fun add(
        profile: Profile,
        content: SessionContent,
    ): Outcome<Unit> = vault.add(content.toSession(profile)).then { Outcome.Success(Unit) }

    private fun StoredSession.toContent() =
        SessionContent(login = login, displayName = displayName, email = email, credential = credential)

    private fun SessionContent.toSession(profile: Profile) =
        StoredSession(
            profile = profile,
            login = login,
            displayName = displayName,
            email = email,
            credential = credential,
        )
}
