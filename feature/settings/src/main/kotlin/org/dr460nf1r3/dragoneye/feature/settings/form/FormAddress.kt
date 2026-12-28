package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.net.URI
import java.net.URISyntaxException

private const val HTTPS = "https://"
private const val HTTPS_PORT = 443
private const val NO_PORT = -1

/** The user can leave out the scheme. The rest stays as it is, because the issuer must be equal to the server's. */
internal fun address(text: String): String = text.trim().let { if ("://" in it) it else HTTPS + it }

internal fun problemOfAddress(text: String): FormProblem? {
    val address = address(text)
    return when {
        text.isBlank() -> FormProblem.MISSING
        !address.startsWith(HTTPS, ignoreCase = true) -> FormProblem.NOT_HTTPS
        !isServer(address) -> FormProblem.NOT_AN_ADDRESS
        else -> null
    }
}

private fun isServer(address: String): Boolean =
    uriOf(address)?.let { it.userInfo == null && it.query == null && it.fragment == null } ?: false

/** The hosts that the app connects to for this profile. */
internal fun Profile.hosts(): Set<String> =
    listOfNotNull(grafanaUrl, relayUrl, (login as? LoginMethod.Oidc)?.issuer).mapNotNullTo(mutableSetOf()) {
        uriOf(it)?.host
    }

// The host and the port decide who gets a credential.
internal fun serverOf(text: String): Pair<String, Int>? =
    uriOf(address(text))?.let { it.host.lowercase() to if (it.port == NO_PORT) HTTPS_PORT else it.port }

private fun uriOf(address: String): URI? =
    try {
        URI(address).takeIf { !it.host.isNullOrEmpty() }
    } catch (_: URISyntaxException) {
        null
    }
