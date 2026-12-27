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

    companion object {
        private val HEADER_TEXT = Regex("[!-~]+")

        /** Null if [pasted] cannot be a token. OkHttp throws for a header with such a character. */
        fun parse(pasted: String): ServiceAccountToken? =
            pasted.trim().takeIf(HEADER_TEXT::matches)?.let { ServiceAccountToken(Secret(it)) }
    }
}
