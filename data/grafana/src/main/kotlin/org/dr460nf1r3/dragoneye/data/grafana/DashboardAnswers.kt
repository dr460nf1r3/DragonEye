package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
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
    ): Outcome<Answer> =
        http.read(profile, ApiRequest(Method.GET, "/api/dashboards/uid/${pathSegment(uid)}")).then { classic ->
            parserThreads.parse { decode<Classic>(classic, subject = "The dashboard") }.then { answer ->
                val version = answer.dashboard?.text("schemaVersion")?.toIntOrNull()
                val isOld = version != null && version < CONVERTED_VERSION
                val text = if (isOld) converted(profile, uid, classic) else Outcome.Success(classic)
                text.then { Outcome.Success(Answer(it, answer.meta.annotationsPermissions.dashboard)) }
            }
        }

    private suspend fun converted(
        profile: Profile,
        uid: String,
        classic: String,
    ): Outcome<String> =
        http.frontendSettings(profile, parserThreads).then { settings ->
            if (settings.namespace == null) {
                Outcome.Success(classic)
            } else {
                val folder = "/apis/dashboard.grafana.app/v1/namespaces/${pathSegment(settings.namespace)}"
                val answer = http.read(profile, ApiRequest(Method.GET, "$folder/dashboards/${pathSegment(uid)}"))
                val isMissing = answer is Outcome.Failure && answer.error == StackError.NotFound
                if (isMissing) Outcome.Success(classic) else answer
            }
        }

    @Serializable
    private data class Classic(
        val dashboard: JsonObject? = null,
        val meta: Meta = Meta(),
    )

    @Serializable
    private data class Meta(
        val annotationsPermissions: Permissions = Permissions(),
    )

    @Serializable
    private data class Permissions(
        val dashboard: AnnotationRights = AnnotationRights(),
    )

    /** Only the classic API tells what the user can do with the annotations. */
    data class Answer(
        val text: String,
        val annotationRights: AnnotationRights,
    )

    private companion object {
        /** The later versions only changed options that the app does not have. */
        const val CONVERTED_VERSION = 39
    }
}
