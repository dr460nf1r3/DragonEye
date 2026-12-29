package org.dr460nf1r3.dragoneye.core.auth.oidc

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret

/** The [address] that ends the browser step, and its [query]. Each app on the phone can open such an address. */
internal class LoginRedirect private constructor(
    private val address: String,
    private val query: HttpUrl,
) {
    val code: Secret?
        get() = query.queryParameter("code")?.let(::Secret)
    val error: String?
        get() = query.queryParameter("error")

    fun answers(login: PendingLogin): Boolean {
        val issuer = query.queryParameter("iss")
        val isFromIssuer = if (issuer == null) !login.hasIssuerInRedirect else issuer == login.issuer
        val isForClient = address == login.client.redirect.address
        return isForClient && isFromIssuer && query.queryParameter("state") == login.state.value
    }

    companion object {
        /** The HTTP client can parse a query, but not an address with the scheme of the app. */
        fun parse(callback: String): LoginRedirect? =
            "https://localhost/?${callback.substringAfter(delimiter = '?', missingDelimiterValue = "")}"
                .toHttpUrlOrNull()
                ?.let { query -> LoginRedirect(address = callback.substringBefore('?'), query = query) }
    }
}
