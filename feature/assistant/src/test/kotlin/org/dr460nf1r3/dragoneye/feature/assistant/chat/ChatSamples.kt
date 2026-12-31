package org.dr460nf1r3.dragoneye.feature.assistant.chat

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.chat.ToolStep
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-12-31T12:00:00Z")
internal const val FULL_DISK = """node_filesystem_avail_bytes{instance="db1"} == 0"""
internal const val NO_SPACE = """{job="postgres"} |= "No space""""
internal val HOUR = TimeWindow(from = "now-1h", to = "now")

internal val MODEL = ChatModel(name = "claude-opus", server = "api.anthropic.com", access = Access.SUGGEST_CHANGES)

internal val STEPS =
    listOf(
        ToolStep(
            id = 0,
            tool = ToolName.LIST_ALERTS,
            target = StepTarget.Alerts(),
            state = StepState.Loaded(ResultSize(count = 5, unit = ResultSize.Unit.ALERTS)),
        ),
        ToolStep(
            id = 1,
            tool = ToolName.QUERY_METRICS,
            query = FULL_DISK,
            target = StepTarget.Console(ConsoleQuery(FULL_DISK, window = HOUR)),
            state = StepState.Loaded(ResultSize(count = 1, unit = ResultSize.Unit.SERIES)),
        ),
        ToolStep(
            id = 2,
            tool = ToolName.QUERY_LOGS,
            query = NO_SPACE,
            target = StepTarget.Logs(NO_SPACE, HOUR),
            state = StepState.Loaded(ResultSize(count = 200, unit = ResultSize.Unit.LINES, isPartial = true)),
        ),
        ToolStep(
            id = 3,
            tool = ToolName.READ_PANEL,
            query = "Backups",
            state = StepState.Failed("The panel has no data source."),
        ),
    )

internal val ANSWER =
    """
    **The disk of db1 is full.** This explains all five alerts.

    | Time | What happened |
    | --- | --- |
    | 11:20 | The backup starts |
    | 11:48 | The disk has no space |

    The next check is the size of the old backups:

    ```promql
    $FULL_DISK
    ```
    """.trimIndent()

internal val CONTEXT = ScreenContext.Alerts(active = 5)

internal val TURN =
    ChatTurn(
        question = "Do these alerts have one cause?",
        context = CONTEXT,
        texts = listOf(ANSWER),
        steps = STEPS,
        end = TurnEnd.Completed,
    )

internal val SILENCE =
    SuggestedAction.CreateSilence(
        matchers =
            listOf(
                LabelMatcher(name = "instance", value = "db1"),
                LabelMatcher(name = "alertname", value = "Disk.*|Postgres.*", LabelMatcher.Operation.MATCHES),
            ),
        minutes = 120,
        comment = "The backups are being removed.",
    )

internal fun suggestion(
    action: SuggestedAction = SILENCE,
    status: SuggestionStatus = SuggestionStatus.Open(),
    checkedAt: Instant = NOW,
) = Suggestion(
    id = SuggestionId(1),
    action = action,
    checkedAt = checkedAt,
    alerts = 5.takeIf { action is SuggestedAction.SavesSilence },
    status = status,
)

/** A chat whose last turn has the [suggestions]. */
internal fun chatOf(
    turn: ChatTurn = TURN,
    vararg suggestions: Suggestion,
): ChatScreenState =
    ChatScreenState(
        model = MODEL,
        chat = ChatId("chat"),
        turns = listOf(turn.copy(suggestions = suggestions.toList()).shown()),
        tokens = TokenUsage(input = 48_210, output = 1_302),
    )

/** A request with the access _Free queries_. */
internal val FREE_QUERY =
    ToolStep(
        id = 9,
        tool = ToolName.QUERY_DATA_SOURCE,
        query = "SELECT name, size FROM backups",
        state = StepState.Loaded(ResultSize(count = 7, unit = ResultSize.Unit.ROWS)),
        source = "Billing",
    )
