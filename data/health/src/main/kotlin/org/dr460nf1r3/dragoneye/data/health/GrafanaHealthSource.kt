package org.dr460nf1r3.dragoneye.data.health

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/** Grafana answers without a login too, and with the status 503 if it cannot use its database. */
public class GrafanaHealthSource(
    private val http: AuthenticatedHttp,
) {
    internal suspend fun health(profile: Profile): Outcome<GrafanaHealth> =
        http.send(profile, ApiRequest(ApiRequest.Method.GET, path = "/api/health")).then { read(it.body) }

    private fun read(body: String): Outcome<GrafanaHealth> =
        try {
            val answer = tolerant.decodeFromString<Answer>(body)
            Outcome.Success(GrafanaHealth(answer.version, isDatabaseWorking = answer.database == "ok"))
        } catch (exception: SerializationException) {
            Outcome.Failure(StackError.Malformed("The health of Grafana is not readable: $exception"))
        }

    @Serializable
    private data class Answer(
        val database: String,
        val version: String? = null,
    )

    private companion object {
        /** A newer Grafana can send more fields. */
        val tolerant = Json { ignoreUnknownKeys = true }
    }
}
