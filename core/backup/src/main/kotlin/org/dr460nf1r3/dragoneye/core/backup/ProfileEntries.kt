package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.HttpsServer
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.SilenceRules

internal fun Profile.toEntry(): ProfileEntry =
    ProfileEntry(
        name = name,
        grafanaUrl = grafanaUrl,
        relayUrl = relayUrl,
        login = login,
        areUserCertificatesTrusted = areUserCertificatesTrusted,
        prometheusUid = prometheusUid,
        alertmanagerUid = alertmanagerUid,
        lokiUid = lokiUid,
        isLokiDeclined = isLokiDeclined,
        silenceRules = silenceRules,
        feedHosts = feedHosts,
    )

internal fun ProfileEntry.toProfile(id: ProfileId): Profile =
    Profile(
        id = id,
        name = name,
        login = login,
        grafanaUrl = grafanaUrl,
        prometheusUid = prometheusUid,
        alertmanagerUid = alertmanagerUid,
        relayUrl = relayUrl,
        areUserCertificatesTrusted = areUserCertificatesTrusted,
        silenceRules = silenceRules,
        lokiUid = lokiUid,
        isLokiDeclined = isLokiDeclined,
        feedHosts = feedHosts,
    )

/** The rules of the form of a profile. Anybody can write a file, and the credential goes to these addresses. */
internal fun ProfileEntry.isValid(): Boolean {
    val grafana = HttpsServer.parse(grafanaUrl)
    return name.isNotBlank() &&
        grafana != null &&
        relayUrl?.isRelayOf(grafana) != false &&
        login.isValid() &&
        silenceRules.acknowledgementMinutes in SilenceRules.ACKNOWLEDGEMENT_MINUTES &&
        silenceRules.confirmationLimit in SilenceRules.CONFIRMATION_LIMITS
}

private fun String.isRelayOf(grafana: HttpsServer): Boolean {
    val relay = HttpsServer.parse(this)
    return relay != null && relay != grafana
}

private fun LoginMethod.isValid(): Boolean =
    when (this) {
        is LoginMethod.Oidc -> {
            HttpsServer.parse(issuer) != null &&
                clientId.isNotBlank() &&
                "openid" in scopes &&
                parameters.keys.none { it.isBlank() }
        }

        LoginMethod.Password, LoginMethod.ServiceAccount -> {
            true
        }
    }
