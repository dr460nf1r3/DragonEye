package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.LAST_DAY
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class ListAnnotations(
    private val source: AnnotationSource,
    private val moments: Moments,
) : Tool<ListAnnotations.Input>(
        ToolName.LIST_ANNOTATIONS,
        Input.serializer(),
        "Lists what people and programs noted in Grafana for a period, for example deployments. The newest is first.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val range = moments.periodOf(TimeWindow(from = input.from, to = input.to))
        val request =
            AnnotationListRequest(
                limit = AssistantLimits.ROWS,
                tags = input.tags,
                dashboardUid = input.dashboard,
                range = range,
            )
        return PreparedCall((input.tags + listOfNotNull(input.dashboard)).joinToString()) {
            val found = source.list(profile, request).orFail()
            Listing(ResultSize.Unit.ANNOTATIONS, line = ::lineOf)
                .answer(found, listOf(moments.note()), hasMore = found.size >= AssistantLimits.ROWS)
        }
    }

    private fun lineOf(annotation: ChartEvent.Annotation): String {
        val end = annotation.end?.let { " to ${moments.text(it)}" }.orEmpty()
        val author = annotation.author?.let { " author=${shortLine(it)}" }.orEmpty()
        val place = "dashboard=${annotation.dashboardUid ?: "-"} panel=${annotation.panelId ?: "-"}"
        return "- id=${annotation.id ?: "-"} ${moments.text(annotation.start)}$end $place " +
            "tags=${annotation.tags.map(::shortLine)}$author text=${shortLine(annotation.text)}"
    }

    @Serializable
    data class Input(
        @Meaning(TIME_MEANING)
        val from: String = LAST_DAY,
        @Meaning(TIME_MEANING)
        val to: String = NOW,
        @Meaning("Only annotations that have all of these tags.")
        val tags: List<String> = emptyList(),
        @Meaning("The UID of a dashboard, for only its annotations.")
        val dashboard: String? = null,
    )
}
