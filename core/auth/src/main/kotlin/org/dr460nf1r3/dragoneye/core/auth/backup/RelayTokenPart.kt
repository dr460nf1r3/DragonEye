package org.dr460nf1r3.dragoneye.core.auth.backup

import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.auth.session.SessionVault
import org.dr460nf1r3.dragoneye.core.auth.session.StoredRelay
import org.dr460nf1r3.dragoneye.core.auth.session.relayOf
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The way of the token of a relay into a backup. */
internal class RelayTokenPart(
    private val vault: SessionVault,
) : ProfilePart<RelayTokenContent> {
    override val name: String = "relays"
    override val format: KSerializer<RelayTokenContent> = RelayTokenContent.serializer()

    override fun isValid(
        profile: Profile,
        content: RelayTokenContent,
    ): Boolean = profile.relayUrl != null && content.token.isSendable

    override suspend fun read(profile: Profile): Outcome<RelayTokenContent?> =
        vault.read().then { logins ->
            Outcome.Success(logins.relayOf(profile)?.let { RelayTokenContent(it.token) })
        }

    override suspend fun add(
        profile: Profile,
        content: RelayTokenContent,
    ): Outcome<Unit> = vault.keepRelay(profile.id, profile.relayUrl?.let { StoredRelay(it, content.token) })
}
