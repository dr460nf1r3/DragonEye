package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.pathSegment
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/** The server also gives a shared variable a label with this name. */
internal const val FOLDER_ANNOTATION: String = "grafana.app/folder"

// Another error is one of the connection or of the login, and the classic API has it too.
private val StackError.isRefusal: Boolean
    get() = this is StackError.NotFound || this is StackError.Forbidden || this is StackError.Server

/**
 * Gets the JSON of a dashboard. The newer API of Grafana converts an old dashboard, and it is the only one that has the
 * sections of a dashboard in the v2 form. Only the classic API is in all versions of Grafana.
 */
internal class DashboardAnswers(
    private val http: AuthenticatedHttp,
    private val parserThreads: ParserThreads,
) {
    private val sharedSource = SharedVariableSource(http, parserThreads)

    suspend fun read(
        profile: Profile,
        uid: String,
    ): Outcome<DashboardAnswer> {
        val settings = http.frontendSettings(profile, parserThreads)
        val namespace = (settings as? Outcome.Success)?.run { value.namespace }
        return when {
            settings is Outcome.Failure && !settings.error.isRefusal -> settings
            namespace == null -> classic(profile, uid)
            else -> Load(profile, uid, NewerApi(namespace)).newer()
        }
    }

    // Only the classic API tells what the user can do with the annotations.
    private suspend fun classic(
        profile: Profile,
        uid: String,
    ): Outcome<DashboardAnswer> =
        http.read(profile, ApiRequest(Method.GET, "/api/dashboards/uid/${pathSegment(uid)}")).then { text ->
            parserThreads.parse { decode<Classic>(text, subject = "The dashboard") }.then { classic ->
                Outcome.Success(DashboardAnswer(text, annotationRights = classic.meta.annotationsPermissions.dashboard))
            }
        }

    private inner class Load(
        private val profile: Profile,
        private val uid: String,
        private val api: NewerApi,
    ) {
        suspend fun newer(): Outcome<DashboardAnswer> =
            coroutineScope {
                val classic = async { classic(profile, uid) }
                val answer = http.read(profile, api.dashboard(version = "v1", uid = uid))
                val isRefused = answer is Outcome.Failure && answer.error.isRefusal
                val newest = if (isRefused) Outcome.Success(null) else answer.then { completed(it) }
                newest.then { found ->
                    val old = classic.await()
                    if (found == null) old else Outcome.Success(found.copy(annotationRights = old.rights()))
                }
            }

        // A dashboard is also readable without the rights.
        private fun Outcome<DashboardAnswer>.rights() =
            (this as? Outcome.Success)?.run { value.annotationRights } ?: AnnotationRights()

        // Null if the server could not convert the dashboard.
        private suspend fun completed(converted: String): Outcome<DashboardAnswer?> =
            parserThreads.parse { decode<Head>(converted, subject = "The dashboard") }.then { head ->
                val conversion = head.status.conversion
                when {
                    conversion.isFailed -> {
                        Outcome.Success(null)
                    }

                    conversion.storedVersion.startsWith("v2") -> {
                        withShared(head) { sections(converted) }
                    }

                    else -> {
                        withShared(head) { Outcome.Success(DashboardAnswer(converted)) }
                    }
                }
            }

        // The converted form of a v2 dashboard has no tabs, no conditions and no variables of the sections.
        private suspend fun sections(converted: String): Outcome<DashboardAnswer> {
            val stored = http.read(profile, api.dashboard(version = "v2", uid = uid))
            return if (stored is Outcome.Failure && stored.error.isRefusal) {
                Outcome.Success(DashboardAnswer(converted, notices = setOf(DashboardNotice.SIMPLIFIED_SECTIONS)))
            } else {
                stored.then { Outcome.Success(DashboardAnswer(it)) }
            }
        }

        private suspend fun withShared(
            head: Head,
            dashboard: suspend () -> Outcome<DashboardAnswer>,
        ): Outcome<DashboardAnswer> =
            coroutineScope {
                val annotations = head.metadata.annotations
                val choice = sharedChoice(annotations[SHARED_VARIABLES_ANNOTATION])
                if (choice == null) {
                    dashboard()
                } else {
                    val request = async { sharedSource.read(profile, api, folder = annotations[FOLDER_ANNOTATION]) }
                    dashboard().then { Outcome.Success(it.copy(choice = choice).with(request.await())) }
                }
            }

        private fun DashboardAnswer.with(shared: Outcome<SharedVariables>): DashboardAnswer =
            when (shared) {
                is Outcome.Success -> copy(shared = shared.value)
                is Outcome.Failure -> copy(notices = notices + DashboardNotice.MISSING_SHARED_VARIABLES)
            }
    }

    @Serializable
    private data class Classic(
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

    @Serializable
    private data class Head(
        val metadata: Metadata = Metadata(),
        val status: Status = Status(),
    )

    @Serializable
    private data class Metadata(
        val annotations: Map<String, String> = emptyMap(),
    )

    @Serializable
    private data class Status(
        val conversion: Conversion = Conversion(),
    )

    @Serializable
    private data class Conversion(
        @SerialName("failed")
        val isFailed: Boolean = false,
        val storedVersion: String = "",
    )
}
