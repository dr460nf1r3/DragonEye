package org.dr460nf1r3.dragoneye.core.auth.credential

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.Credentials
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.model.LoginMethod

@Serializable
@SerialName("password")
internal data class PasswordCredential(
    val userName: String,
    val password: Secret,
) : Credential {
    override fun sign(request: Request.Builder): Request.Builder {
        val basic = Credentials.basic(username = userName, password = password.value, charset = Charsets.UTF_8)
        return request.header(name = "Authorization", value = basic)
    }

    override fun isFor(method: LoginMethod): Boolean = method == LoginMethod.Password

    /** The header has it in Base64. */
    override fun isSendable(): Boolean = true
}
