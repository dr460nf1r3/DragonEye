package org.dr460nf1r3.dragoneye.feature.settings.form

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.net.URI
import java.net.URISyntaxException

private const val HTTPS = "https://"
private const val HTTPS_PORT = 443
private const val NO_PORT = -1

/** What the user typed. The [oidc] part only counts for [FormMethod.OIDC]. */
@Serializable
data class ProfileForm(
    val name: String = "",
    val method: FormMethod = FormMethod.OIDC,
    val oidc: OidcForm = OidcForm(),
    val grafanaUrl: String = "",
    val relayUrl: String = "",
    val areUserCertificatesTrusted: Boolean = false,
)

internal fun Profile.toForm(): ProfileForm =
    ProfileForm(
        name = name,
        method = login.formMethod,
        oidc = (login as? LoginMethod.Oidc)?.toForm() ?: OidcForm(),
        grafanaUrl = grafanaUrl,
        relayUrl = relayUrl.orEmpty(),
        areUserCertificatesTrusted = areUserCertificatesTrusted,
    )

private val LoginMethod.formMethod: FormMethod
    get() =
        when (this) {
            is LoginMethod.Oidc -> FormMethod.OIDC
            LoginMethod.Password -> FormMethod.PASSWORD
            LoginMethod.ServiceAccount -> FormMethod.SERVICE_ACCOUNT
        }

private fun ProfileForm.loginMethod(): LoginMethod =
    when (method) {
        FormMethod.OIDC -> oidc.toMethod()
        FormMethod.PASSWORD -> LoginMethod.Password
        FormMethod.SERVICE_ACCOUNT -> LoginMethod.ServiceAccount
    }

internal fun ProfileForm.problems(): Map<FormField, FormProblem> =
    listOfNotNull(
        problemOfText(name)?.let { FormField.NAME to it },
        problemOfAddress(grafanaUrl)?.let { FormField.GRAFANA_URL to it },
        problemOfRelay()?.let { FormField.RELAY_URL to it },
    ).toMap() + if (method == FormMethod.OIDC) oidc.problems() else emptyMap()

private fun ProfileForm.problemOfRelay(): FormProblem? =
    if (relayUrl.isBlank()) {
        null
    } else {
        problemOfAddress(relayUrl) ?: FormProblem.SAME_SERVER.takeIf { serverOf(relayUrl) == serverOf(grafanaUrl) }
    }

/** The data sources of the [earlier] profile stay only for the same Grafana, because another one has other UIDs. */
internal fun ProfileForm.toProfile(
    id: ProfileId,
    earlier: Profile?,
): Profile {
    val grafana = address(grafanaUrl)
    val known = earlier?.takeIf { it.grafanaUrl == grafana }
    return Profile(
        id = id,
        name = name.trim(),
        login = loginMethod(),
        grafanaUrl = grafana,
        prometheusUid = known?.prometheusUid.orEmpty(),
        alertmanagerUid = known?.alertmanagerUid,
        relayUrl = relayUrl.ifBlank { null }?.let(::address),
        areUserCertificatesTrusted = areUserCertificatesTrusted,
        lokiUid = known?.lokiUid,
        isLokiDeclined = known?.isLokiDeclined ?: false,
    )
}

/** The user can leave out the scheme. The rest stays as it is, because the issuer must be equal to the server's. */
internal fun address(text: String): String = text.trim().let { if ("://" in it) it else HTTPS + it }

internal fun problemOfText(text: String): FormProblem? = FormProblem.MISSING.takeIf { text.isBlank() }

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

// The host and the port decide who gets a credential.
private fun serverOf(text: String): Pair<String, Int>? =
    uriOf(address(text))?.let { it.host.lowercase() to if (it.port == NO_PORT) HTTPS_PORT else it.port }

private fun uriOf(address: String): URI? =
    try {
        URI(address).takeIf { !it.host.isNullOrEmpty() }
    } catch (_: URISyntaxException) {
        null
    }
