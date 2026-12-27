package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Instant

class FakeAlertSource(
    /** Each call fails with this error while it is not null. */
    var error: StackError? = null,
) : AlertSource {
    val alerts = mutableListOf<Alert>()
    val groups = mutableListOf<AlertGroup>()
    val receivers = mutableListOf("default")
    var status =
        AlertmanagerStatus(
            version = "0.35.1",
            startedAt = Instant.EPOCH,
            cluster = AlertmanagerStatus.Cluster(AlertmanagerStatus.State.DISABLED, peers = emptyList()),
        )

    override suspend fun alerts(profile: Profile): Outcome<List<Alert>> = error.orElse { alerts.toList() }

    override suspend fun groups(profile: Profile): Outcome<List<AlertGroup>> = error.orElse { groups.toList() }

    override suspend fun receivers(profile: Profile): Outcome<List<String>> = error.orElse { receivers.toList() }

    override suspend fun status(profile: Profile): Outcome<AlertmanagerStatus> = error.orElse { status }
}
