package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity

/** Grafana answers it with a [GrafanaUser] for a user and for a service account. */
internal val WHO_AM_I = ApiRequest(ApiRequest.Method.GET, "/api/user")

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
