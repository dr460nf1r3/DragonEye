package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.LAST_DAY
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.NOW
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.TIME_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.matchersIn
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class ReadAlertHistory(
    private val history: AlertHistory,
    private val moments: Moments,
) : Tool<ReadAlertHistory.Input>(
        ToolName.ALERT_HISTORY,
        Input.serializer(),
        "Lists the alerts that fired at some time in a period, also the resolved ones. The newest start is first.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val matchers = matchersIn(input.matchers)
        val window = TimeWindow(from = input.from, to = input.to)
        val query = HistoryQuery(moments.periodOf(window), matchers, limit = AssistantLimits.ROWS)
        return PreparedCall(matchers.joinToString(), StepTarget.History(matchers, window)) {
            val page = history.find(profile, query).orFail()
            Listing<AlertOccurrence>(ResultSize.Unit.OCCURRENCES, line = moments::lineOf)
                .answer(page.occurrences, listOf(moments.note()), hasMore = page.next != null)
        }
    }

    @Serializable
    data class Input(
        @Meaning(TIME_MEANING)
        val from: String = LAST_DAY,
        @Meaning(TIME_MEANING)
        val to: String = NOW,
        @Meaning(MATCHER_MEANING)
        val matchers: List<String> = emptyList(),
    )
}
