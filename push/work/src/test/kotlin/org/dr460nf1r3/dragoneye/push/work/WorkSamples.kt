package org.dr460nf1r3.dragoneye.push.work

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Instant

internal val WITH_RELAY = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager", relayUrl = "https://relay.example.org")
internal val WITHOUT_RELAY = WITH_RELAY.copy(relayUrl = null)

internal fun scopeOf(vararg alerts: String) = RefreshScope.naming(alerts.map(::Fingerprint).toSet())

internal fun silenceUntil(
    end: Instant,
    id: String = "maintenance",
) = Silence(
    id = SilenceId(id),
    matchers = listOf(LabelMatcher(name = "alertname", value = "Disk")),
    start = Instant.EPOCH,
    end = end,
    creator = "Dragon",
    comment = "Maintenance",
    annotations = emptyMap(),
    state = SilenceState.ACTIVE,
)
