package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** A profile for a test that does not depend on its values. A test that does writes them with `copy`. */
val SAMPLE_PROFILE =
    Profile(
        id = ProfileId("home"),
        name = "Home",
        login = LoginMethod.Oidc(issuer = "https://auth.example.org", clientId = "dragoneye"),
        grafanaUrl = "https://grafana.example.org",
        prometheusUid = "prometheus",
        alertmanagerUid = null,
        relayUrl = null,
        areUserCertificatesTrusted = false,
    )
