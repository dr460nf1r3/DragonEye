package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import java.time.ZoneId

private const val RATE_INTERVAL = "\$__rate_interval"

/** The language, the field and the controls. Without a data source for the language, only its buttons are there. */
@Composable
internal fun ConsoleEditor(
    state: ConsoleState.Open,
    text: TextFieldState,
    zone: ZoneId,
    place: CursorPlace,
    choice: SuggestionChoice,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val query = state.query
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.partGap),
        modifier = modifier.padding(bottom = spacing.partGap),
    ) {
        ConnectedChoice(
            options = QueryLanguage.entries,
            chosen = query.language,
            onChoose = actions.onShowLanguage,
        ) { stringResource(if (it == QueryLanguage.PROMQL) R.string.query_promql else R.string.query_logql) }
        if (state.hasSource) {
            QueryEditor(
                text = text,
                language = query.language,
                place = place,
                choice = choice,
                actions = actions,
            )
            if (query.hasUnknownMacro) ProblemText(R.string.console_rate_interval)
            QueryControls(
                query = query,
                period = state.period,
                zone = zone,
                isRunning = state.result.isRunning,
                actions = actions,
            )
        }
    }
}

private val ConsoleQuery.hasUnknownMacro: Boolean
    get() = language == QueryLanguage.LOGQL && RATE_INTERVAL in expression
