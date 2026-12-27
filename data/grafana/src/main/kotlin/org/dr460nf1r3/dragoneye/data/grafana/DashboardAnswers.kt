package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * Gets the JSON of a dashboard. The classic API gives an old dashboard as the user saved it, and the newer API of
 * Grafana converts it. Only the classic API is in all versions of Grafana.
 */
internal class DashboardAnswers(
    private val http: AuthenticatedHttp,
    private val parserThreads: ParserThreads,
) {
    suspend fun read(
        profile: Profile,
        uid: String,
    ): Outcome<String> =
        http.read(profile, ApiRequest(Method.GET, "/api/dashboards/uid/${pathSegment(uid)}")).then { classic ->
            parserThreads.parse { decode<Classic>(classic, subject = "The dashboard") }.then { answer ->
                val version = answer.dashboard?.text("schemaVersion")?.toIntOrNull()
                val isOld = version != null && version < CONVERTED_VERSION
                if (isOld) converted(profile, uid, classic) else Outcome.Success(classic)
            }
        }

    private suspend fun converted(
        profile: Profile,
        uid: String,
        classic: String,
    ): Outcome<String> =
        http.read(profile, ApiRequest(Method.GET, "/api/frontend/settings")).then { text ->
            decode<Settings>(text, subject = "The settings").then { settings ->
                if (settings.namespace == null) {
                    Outcome.Success(classic)
                } else {
                    val folder = "/apis/dashboard.grafana.app/v1/namespaces/${pathSegment(settings.namespace)}"
                    val answer = http.read(profile, ApiRequest(Method.GET, "$folder/dashboards/${pathSegment(uid)}"))
                    val isMissing = answer is Outcome.Failure && answer.error == StackError.NotFound
                    if (isMissing) Outcome.Success(classic) else answer
                }
            }
        }

    @Serializable
    private data class Classic(
        val dashboard: JsonObject? = null,
    )

    /** The namespace is the name of the organization in the newer API. */
    @Serializable
    private data class Settings(
        val namespace: String? = null,
    )

    private companion object {
        /** The later versions only changed options that the app does not have. */
        const val CONVERTED_VERSION = 39
    }
}
