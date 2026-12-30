package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardViewer
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.picture
import java.time.ZoneOffset

internal fun open(
    query: ConsoleQuery,
    result: ConsoleResult = ConsoleResult(),
) = ConsoleState.Open(query = query, period = CONSOLE_RANGE, result = result)

internal fun suggestions(
    entries: List<Completion>,
    error: StackError?,
) = Suggestions(CompletionList(start = 4, end = 8, entries = entries, error = error), isManual = false)

/** The answer that the screen shows for the [query]. */
internal fun answer(
    query: ConsoleQuery,
    vararg frames: Frame,
) = ConsoleResult.Answer(
    query = query,
    panel = Console(FakeDashboardViewer()).panel(SAMPLE_PROFILE, query),
    data = PanelData(frames.toList(), errors = emptyMap()),
    range = CONSOLE_RANGE,
    readAt = CONSOLE_NOW,
)

/** The picture of the console with this [state] and the cursor at the place [cursor]. */
internal fun screen(
    name: String,
    state: ConsoleState.Open,
    cursor: Int = 0,
) = picture("Console_$name") {
    AtTime(CONSOLE_NOW) {
        ConsoleScreen(
            state = state,
            text = TextFieldState(state.query.expression, TextRange(cursor)),
            zone = ZoneOffset.UTC,
            actions = ConsoleActions(),
        )
    }
}
