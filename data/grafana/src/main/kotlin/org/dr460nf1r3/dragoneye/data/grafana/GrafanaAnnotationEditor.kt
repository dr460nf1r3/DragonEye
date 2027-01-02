package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ofWrite
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

private const val MOST_TAGS = "1000"

public class GrafanaAnnotationEditor
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val parserThreads: ParserThreads,
    ) : AnnotationEditor {
        override suspend fun create(
            profile: Profile,
            target: AnnotationTarget,
            draft: AnnotationDraft,
        ): Outcome<Long> {
            val body = draft.toWire().belongingTo(target)
            return http.read(profile, ApiRequest(Method.POST, ANNOTATIONS_PATH, body = body.toContent())).then { text ->
                parserThreads
                    .parse { decode<Created>(text, subject = "The new annotation") }
                    .ofWrite()
                    .then { Outcome.Success(it.id) }
            }
        }

        override suspend fun update(
            profile: Profile,
            id: Long,
            before: AnnotationDraft,
            after: AnnotationDraft,
        ): Outcome<Unit> {
            val changes = after.toWire().changesOf(before.toWire())
            return if (changes == WireDraft()) {
                Outcome.Success(Unit)
            } else {
                change(profile, ApiRequest(Method.PATCH, pathOf(id), body = changes.toContent()))
            }
        }

        override suspend fun delete(
            profile: Profile,
            id: Long,
        ): Outcome<Unit> = change(profile, ApiRequest(Method.DELETE, pathOf(id)))

        override suspend fun tags(profile: Profile): Outcome<List<String>> {
            val request = ApiRequest(Method.GET, "$ANNOTATIONS_PATH/tags", listOf("limit" to MOST_TAGS))
            return http.read(profile, request).then { text ->
                parserThreads
                    .parse { decode<Tags>(text, subject = "The tags") }
                    .then { answer -> Outcome.Success(answer.result.tags.map { it.tag }) }
            }
        }

        private suspend fun change(
            profile: Profile,
            request: ApiRequest,
        ): Outcome<Unit> = http.read(profile, request).then { Outcome.Success(Unit) }

        private fun pathOf(id: Long) = "$ANNOTATIONS_PATH/$id"

        // An update without an end keeps the old one, and the server ignores a zero. The start removes it.
        private fun AnnotationDraft.toWire() =
            WireDraft(
                time = start.toEpochMilli(),
                timeEnd = (end ?: start).toEpochMilli(),
                text = text,
                tags = tags,
            )

        private fun WireDraft.belongingTo(target: AnnotationTarget) =
            when (target) {
                is AnnotationTarget.OfPanel -> copy(dashboardUID = target.dashboardUid, panelId = target.panelId)
                is AnnotationTarget.OfDashboard -> copy(dashboardUID = target.dashboardUid)
                AnnotationTarget.Organisation -> this
            }

        private fun WireDraft.changesOf(before: WireDraft) =
            WireDraft(
                time = time.takeIf { it != before.time },
                timeEnd = timeEnd.takeIf { it != before.timeEnd },
                text = text.takeIf { it != before.text },
                tags = tags.takeIf { it != before.tags },
            )

        private fun WireDraft.toContent() = RequestContent.Json(Json.encodeToString(this))

        /** The encoder leaves out each part that is null. */
        @Serializable
        private data class WireDraft(
            val time: Long? = null,
            val timeEnd: Long? = null,
            val text: String? = null,
            val tags: List<String>? = null,
            val dashboardUID: String? = null,
            val panelId: Long? = null,
        )

        @Serializable
        private data class Created(
            val id: Long,
        )

        @Serializable
        private data class Tags(
            val result: Result,
        ) {
            @Serializable
            data class Result(
                val tags: List<Tag> = emptyList(),
            )

            @Serializable
            data class Tag(
                val tag: String,
            )
        }
    }
