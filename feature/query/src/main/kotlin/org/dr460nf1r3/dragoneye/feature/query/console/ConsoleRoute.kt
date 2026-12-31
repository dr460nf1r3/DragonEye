package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.ui.navigation.ReportContent
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleLinks

/** The view model saves the text of the editor, so the state of the field is only for this composition. */
@Composable
internal fun ConsoleRoute(
    key: ConsoleKey,
    onBack: () -> Unit,
    links: ConsoleLinks,
    isSignedOut: Boolean,
    modifier: Modifier = Modifier,
    viewModel: ConsoleViewModel = hiltViewModel<ConsoleViewModel, ConsoleViewModel.Factory> { it.create(key) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportContent(remember(state) { state.shown() })
    val text = rememberTextFieldState(viewModel.expression)
    LaunchedEffect(viewModel, text) {
        snapshotFlow { text.text.toString() to text.selection.end }.collect { (query, cursor) ->
            viewModel.edit(query, cursor)
        }
    }
    ConsoleScreen(
        state = if (isSignedOut) state.signedOut() else state,
        text = text,
        zone = deviceZone(),
        firstName = key.prefill?.values,
        actions =
            ConsoleActions(
                onBack = onBack.takeIf { key.query != null },
                links = links,
                onRun = { viewModel.run() },
                onStop = viewModel::stop,
                onShowLanguage = { language -> viewModel.show(language)?.let(text::apply) },
                onShowMode = { viewModel.show(mode = it) },
                onShowWindow = { viewModel.show(window = it) },
                onMeasure = viewModel::measure,
                onSuggest = { viewModel.suggest() },
                onCloseSuggestions = viewModel::closeSuggestions,
                onTake = { entry -> viewModel.take(entry)?.let(text::apply) },
                onSave = viewModel::save,
                onForgetNotice = viewModel::forgetNotice,
            ),
        modifier = modifier,
    )
}

private fun TextFieldState.apply(change: CompletionList.Edit) {
    edit {
        replace(start = 0, end = length, text = change.query)
        selection = TextRange(change.cursor)
    }
}
