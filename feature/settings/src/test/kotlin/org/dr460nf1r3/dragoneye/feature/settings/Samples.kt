package org.dr460nf1r3.dragoneye.feature.settings

import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

internal val HOME =
    Profile(
        id = ProfileId("home"),
        name = "Home",
        login = LoginMethod.Oidc(issuer = "https://auth.example.org", clientId = "dragoneye"),
        grafanaUrl = "https://grafana.example.org",
        prometheusUid = "main",
        alertmanagerUid = "alerts",
        relayUrl = null,
        areUserCertificatesTrusted = false,
    )
internal val WORK = HOME.copy(id = ProfileId("work"), name = "Work")
internal val DRAGON = SessionState.SignedIn(UserIdentity(login = "dragon", displayName = "Dragon", email = null))

internal val MAIN_PROMETHEUS = DataSource(uid = "main", name = "Prometheus", type = "prometheus", isDefault = true)
internal val OLD_PROMETHEUS = DataSource(uid = "old", name = "Old Prometheus", type = "prometheus", isDefault = false)
internal val ALERTS = DataSource(uid = "alerts", name = "Alertmanager", type = "alertmanager", isDefault = false)
internal val LOGS = DataSource(uid = "logs", name = "Loki", type = "loki", isDefault = false)
