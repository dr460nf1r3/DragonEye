package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity

/** The answer of `/api/user`. For a service account, Grafana gives its login as the email address. */
@Serializable
internal class GrafanaUser(
    private val login: String,
    private val name: String? = null,
    private val email: String? = null,
) {
    fun toIdentity(): UserIdentity =

        UserIdentity(
            login = login,
            displayName = name?.ifBlank { null },
            email = email?.takeUnless { it.isBlank() || it == login },
        )
}
