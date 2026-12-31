package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.accepts
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.matchersIn
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.model.Profile

internal const val MATCHER_MEANING =
    """Matchers of Alertmanager such as `job="node"` or `severity=~"critical|warning"`. All of them must match."""

internal class ListAlerts(
    private val source: AlertSource,
    private val moments: Moments,
) : Tool<ListAlerts.Input>(
        ToolName.LIST_ALERTS,
        Input.serializer(),
        "Lists the alerts that fire now, with their labels, state, start and fingerprint. The worst severity is " +
            "first. An alert that is resolved is only in alert_history.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val filter = AlertFilter(input.states, input.severities, matchers = matchersIn(input.matchers))
        return PreparedCall(filter.text(), StepTarget.Alerts(filter)) {
            val found = source.alerts(profile).orFail().filter(filter::accepts)
            val sorted = found.sortedWith(compareBy(Alert::severity).thenByDescending(Alert::startedAt))
            Listing<Alert>(ResultSize.Unit.ALERTS, line = moments::lineOf).answer(sorted, listOf(moments.note()))
        }
    }

    private fun AlertFilter.text(): String = (states + severities + matchers).joinToString()

    @Serializable
    data class Input(
        @Meaning("Only alerts with one of these states. Empty is all states.")
        val states: Set<AlertState> = emptySet(),
        @Meaning("Only alerts with one of these severities. Empty is all severities.")
        val severities: Set<AlertSeverity> = emptySet(),
        @Meaning(MATCHER_MEANING)
        val matchers: List<String> = emptyList(),
    )
}
