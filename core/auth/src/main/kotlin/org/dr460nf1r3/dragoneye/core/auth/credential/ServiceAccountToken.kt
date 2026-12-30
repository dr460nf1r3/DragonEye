package org.dr460nf1r3.dragoneye.core.auth.credential

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.model.LoginMethod

@Serializable
@SerialName("serviceAccount")
internal data class ServiceAccountToken(
    val token: Secret,
) : Credential {
    override fun sign(request: Request.Builder): Request.Builder = request.withBearer(token)

    override fun isFor(method: LoginMethod): Boolean = method == LoginMethod.ServiceAccount

    override fun isSendable(): Boolean = token.isSendable

    companion object {
        /** Null if [pasted] cannot be a token. */
        fun parse(pasted: String): ServiceAccountToken? = Secret.parse(pasted)?.let(::ServiceAccountToken)
    }
}
