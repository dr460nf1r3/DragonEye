package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.queryview.QueryField
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The field for the query with the button for the suggestions. */
@Composable
internal fun QueryEditor(
    text: TextFieldState,
    language: QueryLanguage,
    place: CursorPlace,
    choice: SuggestionChoice,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    val isLogql = language == QueryLanguage.LOGQL
    QueryField(
        text = text,
        description = stringResource(if (isLogql) R.string.console_editor_logql else R.string.console_editor),
        sample = stringResource(if (isLogql) R.string.console_editor_logql_sample else R.string.console_editor_sample),
        onRun = actions.onRun,
        modifier = modifier,
        fieldModifier = Modifier.onPreviewKeyEvent { choice.handle(it, actions) },
        textModifier = with(place) { Modifier.cursorText() },
        scroll = place.scroll,
        onTextLayout = { place.layout = it },
    ) { ListButton(choice.isOpen, actions) }
}

@Composable
private fun ListButton(
    isListOpen: Boolean,
    actions: ConsoleActions,
) {
    val icon = if (isListOpen) Icons.drawable.ui_collapse else Icons.drawable.ui_expand
    val label = if (isListOpen) R.string.console_hide_suggestions else R.string.console_show_suggestions
    IconButton(
        onClick = if (isListOpen) actions.onCloseSuggestions else actions.onSuggest,
        modifier = Modifier.iconAtEnd(),
    ) {
        Icon(painterResource(icon), stringResource(label))
    }
}
