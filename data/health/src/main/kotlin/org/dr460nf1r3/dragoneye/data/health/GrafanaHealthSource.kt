package org.dr460nf1r3.dragoneye.data.health

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** Grafana answers without a login too, and with the status 503 if it cannot use its database. */
public class GrafanaHealthSource(
    private val http: AuthenticatedHttp,
) {
    internal suspend fun health(profile: Profile): Outcome<GrafanaHealth> =
        http
            .send(profile, ApiRequest(ApiRequest.Method.GET, path = "/api/health"))
            .then { decode<Answer>(it) }
            .then { Outcome.Success(GrafanaHealth(it.version, isDatabaseWorking = it.database == "ok")) }

    @Serializable
    private data class Answer(
        val database: String,
        val version: String? = null,
    )
}
