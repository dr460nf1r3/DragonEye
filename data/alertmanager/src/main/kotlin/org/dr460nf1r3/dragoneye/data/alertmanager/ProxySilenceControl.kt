package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.builtins.ListSerializer
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.pathSegment
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** Changes the silences through the data source proxy of Grafana, which refuses a write of a Viewer. */
public class ProxySilenceControl(
    http: AuthenticatedHttp,
    threads: ParserThreads,
) : SilenceControl {
    private val api = AlertmanagerApi(http, threads)

    override suspend fun silences(profile: Profile): Outcome<List<Silence>> =
        api.read(profile, "silences", ListSerializer(SilenceAnswer.serializer())) { answers ->
            answers.map { it.toSilence() }
        }

    override suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId> {
        val fields = AlertmanagerApi.JSON.encodeToString(SilenceFields.serializer(), SilenceFields(draft))
        return api
            .post(profile = profile, endpoint = "silences", json = fields, format = SavedSilence.serializer())
            .then { Outcome.Success(it.toId()) }
    }

    override suspend fun expire(
        profile: Profile,
        id: SilenceId,
    ): Outcome<Unit> = api.delete(profile, "silence/${pathSegment(id.value)}")
}
