package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

private val PARAMETERS_THAT_REPLACE_OTHERS = setOf("response_mode", "request", "request_uri")

/** A login that waits for the browser. */
@Serializable
internal data class PendingLogin(
    val profile: Profile,
    val client: LoginMethod.Oidc,
    val issuer: String,
    val hasIssuerInRedirect: Boolean,
    val state: Secret = Secret.random(),
    val nonce: Secret = Secret.random(),
    val verifier: Secret = Secret.random(),
)

/** Fails if the profile has a parameter that the app itself must set, because the login is then not safe. */
internal fun PendingLogin.addressAt(endpoint: HttpUrl): Outcome<String> {
    val own =
        mapOf(
            "response_type" to "code",
            "client_id" to client.clientId,
            "redirect_uri" to client.redirect.address,
            "scope" to client.scopes.joinToString(" "),
            "state" to state.value,
            "nonce" to nonce.value,
            "code_challenge" to verifier.digest(),
            "code_challenge_method" to "S256",
        )
    val reserved = client.parameters.keys.intersect(own.keys + PARAMETERS_THAT_REPLACE_OTHERS)
    return when {
        reserved.isNotEmpty() -> {
            Outcome.Failure(StackError.Malformed("The profile must not set the parameter ${reserved.first()}"))
        }

        "openid" !in client.scopes -> {
            Outcome.Failure(StackError.Malformed("The scopes of the profile must contain openid"))
        }

        else -> {
            val url = endpoint.newBuilder()
            (own + client.parameters).forEach { (name, value) -> url.addQueryParameter(name, value) }
            Outcome.Success(url.toString())
        }
    }
}
