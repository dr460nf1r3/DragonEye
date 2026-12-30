package org.dr460nf1r3.dragoneye.core.auth.credential

import kotlinx.serialization.Serializable
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import java.time.Instant

/** What a session shows to Grafana. A new login method is a new case, and the rest of the login stays the same. */
@Serializable
internal sealed interface Credential {
    fun sign(request: Request.Builder): Request.Builder

    /** False if the user must sign in again because the profile has another login [method] now. */
    fun isFor(method: LoginMethod): Boolean

    /** False if the app knows without a request that Grafana does not accept the credential any more. */
    fun isValidAt(now: Instant): Boolean = true

    /** False if a request cannot have the credential, which is only possible if it comes from a file of a user. */
    fun isSendable(): Boolean
}

internal fun Request.Builder.withBearer(token: Secret): Request.Builder =
    header(name = "Authorization", value = "Bearer ${token.value}")
