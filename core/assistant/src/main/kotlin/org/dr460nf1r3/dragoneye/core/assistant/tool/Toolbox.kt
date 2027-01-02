package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.investigation.GiveVerdict
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolDescription
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult
import org.dr460nf1r3.dragoneye.core.assistant.read.FindDashboards
import org.dr460nf1r3.dragoneye.core.assistant.read.FindLogLabels
import org.dr460nf1r3.dragoneye.core.assistant.read.FindMetrics
import org.dr460nf1r3.dragoneye.core.assistant.read.ListAlerts
import org.dr460nf1r3.dragoneye.core.assistant.read.ListAnnotations
import org.dr460nf1r3.dragoneye.core.assistant.read.ListDataSources
import org.dr460nf1r3.dragoneye.core.assistant.read.ListRules
import org.dr460nf1r3.dragoneye.core.assistant.read.ListSilences
import org.dr460nf1r3.dragoneye.core.assistant.read.ListTargets
import org.dr460nf1r3.dragoneye.core.assistant.read.NumberQuery
import org.dr460nf1r3.dragoneye.core.assistant.read.QueryDataSource
import org.dr460nf1r3.dragoneye.core.assistant.read.QueryLogs
import org.dr460nf1r3.dragoneye.core.assistant.read.QueryMetrics
import org.dr460nf1r3.dragoneye.core.assistant.read.ReadAlertHistory
import org.dr460nf1r3.dragoneye.core.assistant.read.ReadPanel
import org.dr460nf1r3.dragoneye.core.assistant.read.ReadStackHealth
import org.dr460nf1r3.dragoneye.core.assistant.read.StackSources
import org.dr460nf1r3.dragoneye.core.assistant.suggest.ActionServices
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestAcknowledgement
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestAnnotation
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestNotificationRule
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestSavedQuery
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestSilence
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestStar
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.model.Profile

/** All tools of the assistant. None of them writes, apart from a free query that does. */
public class Toolbox(
    sources: StackSources,
    services: ActionServices,
    actions: SuggestedActions,
    drafts: SilenceDrafts,
    moments: Moments,
) {
    private val tools: Map<ToolName, Tool<*>> =
        (sources.tools(moments) + services.tools(actions, drafts, moments) + GiveVerdict()).associateBy { it.name }

    /** The tools for a new chat, in the order of [ToolName]. The model gets no tool for a service that is missing. */
    public fun namesFor(
        profile: Profile,
        access: Access,
    ): List<ToolName> = ToolName.entries.filter { it.access in access && it.isAvailable(profile) }

    internal fun descriptions(names: List<ToolName>): List<ToolDescription> =
        ToolName.entries.filter(names::contains).map { tools.getValue(it).description }

    /** Ends with a [ToolFailure] if the input is not valid. */
    internal suspend fun prepare(
        profile: Profile,
        name: ToolName,
        input: String,
    ): PreparedCall = tools.getValue(name).prepare(profile, input)

    /** Runs one tool that reads, without a chat. A test uses it to prove each tool against a real stack. */
    public suspend fun read(
        profile: Profile,
        call: ToolCall,
        access: Access = Access.READ_ONLY,
    ): ToolResult =
        try {
            val name = namesFor(profile, access).find { it.text == call.name } ?: fail("There is no such tool.")
            when (val answer = prepare(profile, name, call.input).run()) {
                is ToolAnswer.Read -> {
                    ToolResult(
                        callId = call.id,
                        content = asData(source = call.name, text = answer.text),
                    )
                }

                is ToolAnswer.Suggested, is ToolAnswer.Judged -> {
                    fail("The tool does not read.")
                }
            }
        } catch (failure: ToolFailure) {
            ToolResult(callId = call.id, content = asData(source = call.name, text = failure.reason), isError = true)
        }
}

private fun StackSources.tools(moments: Moments): List<Tool<*>> {
    val numbers = NumberQuery(queries.console, moments)
    return listOf(
        ListAlerts(alerts.source, moments),
        ReadAlertHistory(alerts.history, moments),
        ListSilences(alerts.silences, moments),
        QueryMetrics(numbers),
        FindMetrics(queries.metrics, moments),
        QueryLogs(queries.logs, numbers, moments),
        FindLogLabels(queries.logs, moments),
        ListRules(queries.rules),
        ListTargets(queries.targets, moments),
        ReadStackHealth(health, moments),
        FindDashboards(dashboards.catalog, dashboards.panels),
        ReadPanel(dashboards.panels, moments),
        ListAnnotations(dashboards.annotations, moments),
        ListDataSources(dashboards.catalog),
        QueryDataSource(dashboards.catalog, dashboards.freeQueries, moments),
    )
}

private fun ActionServices.tools(
    actions: SuggestedActions,
    drafts: SilenceDrafts,
    moments: Moments,
): List<Tool<*>> =
    listOf(
        SuggestAcknowledgement(services = silences, actions = actions, drafts = drafts, moments = moments),
        SuggestSilence(silences, actions, moments),
        SuggestAnnotation(dashboards, actions, moments),
        SuggestStar(dashboards.catalog, actions),
        SuggestSavedQuery(queries, actions),
        SuggestNotificationRule(silences.source, notifications.store, actions),
    )
