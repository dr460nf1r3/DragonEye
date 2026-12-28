package org.dr460nf1r3.dragoneye.feature.settings.form

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What the user typed. The [oidc] part only counts for [FormMethod.OIDC]. */
@Serializable
data class ProfileForm(
    val name: String = "",
    val method: FormMethod = FormMethod.OIDC,
    val oidc: OidcForm = OidcForm(),
    val grafanaUrl: String = "",
    val relayUrl: String = "",
    val areUserCertificatesTrusted: Boolean = false,
    val silences: SilenceRulesForm = SilenceRulesForm(),
)

internal fun Profile.toForm(): ProfileForm =
    ProfileForm(
        name = name,
        method = login.formMethod,
        oidc = (login as? LoginMethod.Oidc)?.toForm() ?: OidcForm(),
        grafanaUrl = grafanaUrl,
        relayUrl = relayUrl.orEmpty(),
        areUserCertificatesTrusted = areUserCertificatesTrusted,
        silences = silenceRules.toForm(),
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
    ).toMap() + silences.problems() + if (method == FormMethod.OIDC) oidc.problems() else emptyMap()

private fun ProfileForm.problemOfRelay(): FormProblem? =
    if (relayUrl.isBlank()) {
        null
    } else {
        problemOfAddress(relayUrl) ?: FormProblem.SAME_SERVER.takeIf { serverOf(relayUrl) == serverOf(grafanaUrl) }
    }

/**
 * The data sources of the [earlier] profile stay only for the same Grafana, because another one has other UIDs. Its
 * dashboards also have other feeds, so the user answers the question for them again.
 */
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
        silenceRules = silences.toRules(),
        lokiUid = known?.lokiUid,
        isLokiDeclined = known?.isLokiDeclined ?: false,
        feedHosts = known?.feedHosts.orEmpty(),
    )
}

internal fun problemOfText(text: String): FormProblem? = FormProblem.MISSING.takeIf { text.isBlank() }
