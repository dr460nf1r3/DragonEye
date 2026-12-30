package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.oidc.PendingLogin
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The content of the encrypted file. */
@Serializable
internal data class StoredLogins(
    val sessions: Map<ProfileId, StoredSession> = emptyMap(),
    val pending: PendingLogin? = null,
    val finished: FinishedLogin? = null,
    val relays: Map<ProfileId, StoredRelay> = emptyMap(),
)

/** The token for the relay that the [profile] has now. */
internal fun StoredLogins.relayOf(profile: Profile): StoredRelay? =
    relays[profile.id]?.takeIf { it.url == profile.relayUrl }
