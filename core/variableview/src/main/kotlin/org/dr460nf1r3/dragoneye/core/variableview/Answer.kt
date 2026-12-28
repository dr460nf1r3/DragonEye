package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** Shows the answer to the question that [ask] sends for the [subject], or how to try it again. */
@Composable
internal fun <T> Answer(
    subject: Any,
    ask: suspend () -> Outcome<T>,
    onSignIn: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    val currentAsk by rememberUpdatedState(ask)
    var attempt by remember(subject) { mutableIntStateOf(0) }
    var answer by remember(key1 = subject, key2 = attempt) { mutableStateOf<Outcome<T>?>(null) }
    LaunchedEffect(key1 = subject, key2 = attempt) { answer = currentAsk() }
    when (val current = answer) {
        null -> Waiting()
        is Outcome.Failure -> ErrorCard(error = current.error, onRetry = { attempt++ }, onSignIn = onSignIn)
        is Outcome.Success -> content(current.value)
    }
}

/** The same for a list of texts, which can be a part of all of them. */
@Composable
internal fun SuggestionAnswer(
    subject: Any,
    ask: suspend () -> Outcome<Suggestions>,
    onSignIn: () -> Unit,
    content: @Composable (StableList<String>) -> Unit,
) {
    Answer(subject, ask, onSignIn) { answer ->
        if (!answer.isComplete) {
            NoticeCard(
                severity = Severity.INFO,
                title = stringResource(R.string.variableview_not_complete),
                explanation = stringResource(R.string.variableview_not_complete_hint),
            )
        }
        content(StableList(answer.texts))
    }
}

@Composable
private fun Waiting(modifier: Modifier = Modifier) {
    val description = stringResource(Icons.string.ui_loading)
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth()) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}
