package org.dr460nf1r3.dragoneye.feature.settings.form

import org.dr460nf1r3.dragoneye.core.model.HttpsServer
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val HTTPS = "https://"

/** The user can leave out the scheme. The rest stays as it is, because the issuer must be equal to the server's. */
internal fun address(text: String): String = text.trim().let { if ("://" in it) it else HTTPS + it }

internal fun problemOfAddress(text: String): FormProblem? {
    val address = address(text)
    return when {
        text.isBlank() -> FormProblem.MISSING
        !address.startsWith(HTTPS, ignoreCase = true) -> FormProblem.NOT_HTTPS
        HttpsServer.parse(address) == null -> FormProblem.NOT_AN_ADDRESS
        else -> null
    }
}

/** The hosts that the app connects to for this profile. */
internal fun Profile.hosts(): Set<String> =
    listOfNotNull(grafanaUrl, relayUrl, (login as? LoginMethod.Oidc)?.issuer).mapNotNullTo(mutableSetOf()) {
        HttpsServer.parse(it)?.host
    }

internal fun serverOf(text: String): HttpsServer? = HttpsServer.parse(address(text))
