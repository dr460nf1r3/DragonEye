package org.dr460nf1r3.dragoneye.feature.query.log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey

@Composable
internal fun QueryLogRoute(
    navigator: Navigator,
    onOpenLogs: (expression: String) -> Unit,
    onSignIn: () -> Unit,
    isSignedOut: Boolean,
    modifier: Modifier = Modifier,
    viewModel: QueryLogViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var shown by rememberSaveable { mutableStateOf(ShownList.PAST) }
    QueryLogScreen(
        state = if (isSignedOut) QueryLogState.SignedOut else state,
        shown = shown,
        zone = deviceZone(),
        actions =
            QueryLogActions(
                onBack = navigator::back,
                onSignIn = onSignIn,
                onShow = { shown = it },
                onOpen = { query ->
                    when (query.language) {
                        QueryLanguage.PROMQL -> navigator.open(ConsoleKey(query.toConsoleQuery()))
                        QueryLanguage.LOGQL -> onOpenLogs(query.expression)
                    }
                },
                onDelete = viewModel::delete,
                onDeleteHistory = viewModel::deleteHistory,
                onUndo = viewModel::undo,
                onForget = viewModel::forget,
                onForgetRefusal = viewModel::forgetRefusal,
            ),
        modifier = modifier,
    )
}
