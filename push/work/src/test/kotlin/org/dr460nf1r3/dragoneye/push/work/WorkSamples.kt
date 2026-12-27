package org.dr460nf1r3.dragoneye.push.work

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE

internal val WITH_RELAY = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager", relayUrl = "https://relay.example.org")
internal val WITHOUT_RELAY = WITH_RELAY.copy(relayUrl = null)

internal fun scopeOf(vararg alerts: String) = RefreshScope.naming(alerts.map(::Fingerprint).toSet())
