package org.dr460nf1r3.dragoneye.feature.settings

import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.settings.form.SaveChecks
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelaySetup
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayTokens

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
        lokiUid = "logs",
    )
internal val WORK = HOME.copy(id = ProfileId("work"), name = "Work")
internal val DRAGON = SessionState.SignedIn(UserIdentity(login = "dragon", displayName = "Dragon", email = null))

internal const val RELAY_URL = "https://relay.example.org"

/** For a test without a relay. A call to the history fails the test. */
internal val NO_RELAY =
    RelaySetup(
        FakeRelayTokens(),
        FakeRelayAccountSource { error("There is no relay") },
        FakeAlertHistory { error("There is no relay") },
    )

internal val MAIN_PROMETHEUS = DataSource(uid = "main", name = "Prometheus", type = "prometheus", isDefault = true)
internal val OLD_PROMETHEUS = DataSource(uid = "old", name = "Old Prometheus", type = "prometheus", isDefault = false)
internal val ALERTS = DataSource(uid = "alerts", name = "Alertmanager", type = "alertmanager", isDefault = false)
internal val LOGS = DataSource(uid = "logs", name = "Loki", type = "loki", isDefault = false)
internal val OLD_LOGS = DataSource(uid = "old-logs", name = "Old Loki", type = "loki", isDefault = false)

/** The checks of a phone that blocks nothing and has no app lock. */
internal fun saveChecks(
    localNetwork: FakeLocalNetworkAccess = FakeLocalNetworkAccess(),
    appLock: FakeAppLockSettings = FakeAppLockSettings(),
    unlock: FakeDeviceUnlock = FakeDeviceUnlock(),
) = SaveChecks(localNetwork, appLock, unlock)
