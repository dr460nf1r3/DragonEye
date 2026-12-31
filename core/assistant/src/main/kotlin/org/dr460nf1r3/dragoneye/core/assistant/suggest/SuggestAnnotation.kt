package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.LINE_SIGNS
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.freeText
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Instant

internal class SuggestAnnotation(
    private val services: ActionServices.Dashboards,
    private val actions: SuggestedActions,
    private val moments: Moments,
) : Tool<SuggestAnnotation.Input>(
        ToolName.SUGGEST_ANNOTATION,
        Input.serializer(),
        "Suggests an annotation in Grafana: CREATE needs a dashboard, a panel and a text. CHANGE needs the ID and " +
            "what is new. DELETE needs the ID. It changes nothing until the user taps the button.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        if (input.text?.isBlank() == true) fail("The text is empty.")
        input.text?.let { freeText(name = "text", text = it, permitted = LINE_SIGNS) }
        input.tags?.let { freeText(name = "list of tags", text = it.joinToString()) }
        val start = input.time?.let(::timeOf)
        val end = input.end?.let(::timeOf)
        if (start != null && end != null && end <= start) fail("The end is not after the start.")
        return PreparedCall(input.id?.toString() ?: input.text.orEmpty()) {
            val action =
                when (input.kind) {
                    Kind.CREATE -> create(profile = profile, input = input, start = start, end = end)
                    Kind.CHANGE -> change(profile = profile, input = input, start = start, end = end)
                    Kind.DELETE -> delete(find(profile, input))
                }
            actions.suggest(profile, action)
        }
    }

    // The start of a period that ends far in the future is each time that the period can have.
    private fun timeOf(text: String): Instant = moments.periodOf(TimeWindow(from = text, to = FAR)).start

    private suspend fun create(
        profile: Profile,
        input: Input,
        start: Instant?,
        end: Instant?,
    ): SuggestedAction {
        val uid = input.dashboard ?: fail("CREATE needs a dashboard.")
        val dashboard = services.catalog.load(profile, uid).orFail()
        if (!dashboard.annotationRights.isAddingAllowed) fail("The user may not add annotations to this dashboard.")
        val panel =
            dashboard.rows.flatMap { it.panels }.find {
                it.key.value == input.panel || it.id?.toString() == input.panel
            }
        val panelId = panel?.id ?: fail("The dashboard has no such panel. find_dashboards gives the keys.")
        return SuggestedAction.CreateAnnotation(
            dashboardUid = uid,
            dashboard = dashboard.title,
            panelId = panelId,
            panel = panel.title,
            values =
                AnnotationDraft(
                    text = input.text ?: fail("CREATE needs a text."),
                    tags = input.tags.orEmpty(),
                    start = start ?: moments.now(),
                    end = end,
                ),
            place = dashboard.placeOf(panelId),
        )
    }

    private suspend fun change(
        profile: Profile,
        input: Input,
        start: Instant?,
        end: Instant?,
    ): SuggestedAction {
        val annotation = find(profile, input)
        val before = annotation.toDraft()
        val after =
            before.copy(
                text = input.text ?: before.text,
                tags = input.tags ?: before.tags,
                start = start ?: before.start,
                end = end ?: before.end,
            )
        if (after == before) fail("The annotation already has these values.")
        return SuggestedAction.ChangeAnnotation(
            id = checkNotNull(annotation.id),
            before = before,
            after = after,
            dashboardUid = annotation.dashboardUid,
            place = placeOf(profile, annotation),
        )
    }

    // The suggestion also works without it, so an error of this request has no message.
    private suspend fun placeOf(
        profile: Profile,
        annotation: ChartEvent.Annotation,
    ): PanelPlace? {
        val uid = annotation.dashboardUid
        val panelId = annotation.panelId
        if (uid == null || panelId == null) return null
        return (services.catalog.load(profile, uid) as? Outcome.Success)?.run { value.placeOf(panelId) }
    }

    private fun delete(annotation: ChartEvent.Annotation) =
        SuggestedAction.DeleteAnnotation(
            id = checkNotNull(annotation.id),
            before = annotation.toDraft(),
            dashboardUid = annotation.dashboardUid,
        )

    private suspend fun find(
        profile: Profile,
        input: Input,
    ): ChartEvent.Annotation {
        val id = input.id ?: fail("${input.kind} needs an ID.")
        return services.annotations.find(profile, id, input.dashboard).orFail()
            ?: fail("There is no annotation with this ID. list_annotations gives the IDs.")
    }

    @Serializable
    enum class Kind { CREATE, CHANGE, DELETE }

    @Serializable
    data class Input(
        val kind: Kind,
        @Meaning("The ID of the annotation from list_annotations. Not for CREATE.")
        val id: Long? = null,
        @Meaning("The UID of the dashboard.")
        val dashboard: String? = null,
        @Meaning("The key of the panel from find_dashboards.")
        val panel: String? = null,
        @Meaning("The text of the annotation.")
        val text: String? = null,
        @Meaning("The tags of the annotation.")
        val tags: List<String>? = null,
        @Meaning("$TIME_MEANING Without it, a new annotation is at `$NOW`.")
        val time: String? = null,
        @Meaning("Only for an annotation of a period. $TIME_MEANING")
        val end: String? = null,
    )

    private companion object {
        const val FAR = "now+100y"
    }
}
