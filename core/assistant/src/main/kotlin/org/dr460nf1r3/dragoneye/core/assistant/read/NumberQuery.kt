package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.coroutines.flow.last
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.forModel
import org.dr460nf1r3.dragoneye.core.assistant.tool.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

internal const val KIND_MEANING =
    "INSTANT gives one value for each series at `to`. RANGE gives points from `from` to `to`."

/** Runs PromQL, or LogQL that gives numbers, as the console does. */
internal class NumberQuery(
    private val console: Console,
    private val moments: Moments,
) {
    fun prepare(
        profile: Profile,
        query: ConsoleQuery,
    ): PreparedCall {
        if (query.expression.isBlank()) fail("The expression is empty.")
        moments.periodOf(query.window)
        return PreparedCall(query.expression, StepTarget.Console(query)) { run(profile, query) }
    }

    private suspend fun run(
        profile: Profile,
        query: ConsoleQuery,
    ): ToolAnswer =
        when (val state = console.run(profile, query, AssistantLimits.POINTS).last()) {
            is PanelState.Ready -> {
                FrameText(moments)
                    .answer(state.data, isTable = query.mode == ConsoleQuery.Mode.TABLE)
            }

            is PanelState.Failed -> {
                fail(state.error.forModel())
            }

            PanelState.Loading -> {
                fail("The query has no result.")
            }
        }

    @Serializable
    enum class Kind(
        val mode: ConsoleQuery.Mode,
    ) {
        INSTANT(ConsoleQuery.Mode.TABLE),
        RANGE(ConsoleQuery.Mode.GRAPH),
    }
}
