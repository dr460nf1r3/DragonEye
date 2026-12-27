package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.builtins.ListSerializer
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** Asks Alertmanager through the data source proxy of Grafana. */
public class ProxyAlertSource(
    http: AuthenticatedHttp,
    threads: ParserThreads,
) : AlertSource {
    private val api = AlertmanagerApi(http, threads)

    override suspend fun alerts(profile: Profile): Outcome<List<Alert>> =
        api.read(profile, "alerts", ListSerializer(AlertAnswer.serializer())) { answers ->
            answers.map { it.toAlert() }
        }

    override suspend fun groups(profile: Profile): Outcome<List<AlertGroup>> =
        api.read(profile, "alerts/groups", ListSerializer(GroupAnswer.serializer())) { answers ->
            answers.map { it.toGroup() }
        }

    override suspend fun receivers(profile: Profile): Outcome<List<String>> =
        api.read(profile, "receivers", ListSerializer(ReceiverAnswer.serializer())) { answers ->
            answers.map { it.name }
        }

    override suspend fun status(profile: Profile): Outcome<AlertmanagerStatus> =
        api.read(profile, "status", StatusAnswer.serializer()) { it.toStatus() }
}
