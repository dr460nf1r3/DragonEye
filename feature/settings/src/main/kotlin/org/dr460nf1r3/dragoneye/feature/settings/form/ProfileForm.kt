package org.dr460nf1r3.dragoneye.feature.settings.form

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.net.URI
import java.net.URISyntaxException

private const val HTTPS = "https://"

/** What the user typed. The [oidc] part only counts for [FormMethod.OIDC]. */
@Serializable
data class ProfileForm(
    val name: String = "",
    val method: FormMethod = FormMethod.OIDC,
    val oidc: OidcForm = OidcForm(),
    val grafanaUrl: String = "",
    val areUserCertificatesTrusted: Boolean = false,
)

internal fun Profile.toForm(): ProfileForm =
    ProfileForm(
        name = name,
        method = login.formMethod,
        oidc = (login as? LoginMethod.Oidc)?.toForm() ?: OidcForm(),
        grafanaUrl = grafanaUrl,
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
    ).toMap() + if (method == FormMethod.OIDC) oidc.problems() else emptyMap()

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
        relayUrl = earlier?.relayUrl,
        areUserCertificatesTrusted = areUserCertificatesTrusted,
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
    try {
        val uri = URI(address)
        !uri.host.isNullOrEmpty() && uri.userInfo == null && uri.query == null && uri.fragment == null
    } catch (_: URISyntaxException) {
        false
    }
