package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.annotate
import org.dr460nf1r3.dragoneye.core.assistant.dashboard
import org.dr460nf1r3.dragoneye.core.assistant.panel
import org.dr460nf1r3.dragoneye.core.assistant.silence
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withSaved

internal val OLD_EVENT =
    ChartEvent.Annotation(start = NOW, end = null, text = "Old", tags = listOf("a"), color = "red", id = 4)
internal const val NODE_ALERTS = """{"matchers": ["job=\"node\""]}"""
internal val OWN_MATCHERS = listOf(LabelMatcher(name = "job", value = "own"))

/** A suggestion and a later change of what it is about. */
internal data class LaterChange(
    val suggest: AssistantBench.() -> Unit,
    val change: suspend AssistantBench.() -> Unit,
)

/** One for each kind of object. */
internal val LATER_CHANGES =
    mapOf(
        "new annotation" to
            LaterChange(
                suggest = { annotate("""{"kind": "CREATE", "dashboard": "nodes", "panel": "cpu", "text": "a"}""") },
                change = { catalog.dashboards.replaceAll { dashboard(panel(key = "cpu", title = "RAM")) } },
            ),
        "new annotation of a dashboard" to
            LaterChange(
                suggest = { annotate("""{"kind": "CREATE", "dashboard": "nodes", "text": "a"}""") },
                change = { catalog.dashboards.replaceAll { it.copy(title = "Other") } },
            ),
        "deleted annotation" to
            LaterChange(
                suggest = { suggestFor(OLD_EVENT, """{"kind": "DELETE", "id": 4}""") },
                change = { annotations.listed = Outcome.Success(emptyList()) },
            ),
        "star" to LaterChange(suggest = { suggestStar() }, change = { catalog.dashboards.clear() }),
        "query" to
            LaterChange(
                suggest = {
                    suggest(
                        ToolName.SUGGEST_SAVED_QUERY,
                        """{"name": "Load", "expression": "up", "language": "PROMQL"}""",
                    )
                },
                change = {
                    val own = QueryLog.Saved(name = "Load", expression = "own", mode = null)
                    queries.update(PROFILE.id) { it.withSaved(own) }
                },
            ),
        "notifications" to
            LaterChange(
                suggest = { suggest(ToolName.SUGGEST_NOTIFICATION_RULE, NODE_ALERTS) },
                change = { notifications.updateState(PROFILE.id) { it.copy(matchers = OWN_MATCHERS) } },
            ),
        "end of a silence" to
            LaterChange(
                suggest = {
                    silences.silences += silence()
                    suggest(ToolName.SUGGEST_SILENCE, """{"kind": "END", "id": "s1"}""")
                },
                change = { silences.silences.replaceAll { it.copy(comment = "Other") } },
            ),
    )

internal fun AssistantBench.suggestStar() {
    catalog.dashboards += dashboard()
    suggest(ToolName.SUGGEST_STAR, """{"dashboard": "nodes", "isStarred": true}""")
}

internal fun AssistantBench.suggestFor(
    event: ChartEvent.Annotation,
    input: String,
) {
    annotations.listed = Outcome.Success(listOf(event))
    editor.annotations[4] = event.toDraft()
    suggest(ToolName.SUGGEST_ANNOTATION, input)
}
