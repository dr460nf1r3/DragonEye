package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The [profile] is the one of the login. */
@Serializable
internal data class StoredSession(
    val profile: Profile,
    val login: String,
    val displayName: String?,
    val email: String?,
    val credential: Credential,
) {
    val user: UserIdentity
        get() = UserIdentity(login, displayName, email)

    constructor(profile: Profile, user: UserIdentity, credential: Credential) :
        this(profile, user.login, user.displayName, user.email, credential)
}

/** Another Grafana must never get the credential, so a changed address needs a new login. */
internal fun StoredSession.isFor(current: Profile): Boolean =
    profile.grafanaUrl == current.grafanaUrl && credential.isFor(current.login)
