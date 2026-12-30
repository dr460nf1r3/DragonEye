package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val MAX_MESSAGE_LINES = 4

/** A failed run without a result from before. The same query fails again, so its error has no button to try again. */
@Composable
public fun RunError(
    error: StackError,
    onRun: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (error is StackError.QueryFailed) {
        EmptyState(
            title = error.message().title,
            explanation = error.message().explanation,
            modifier = modifier,
            severity = error.severity,
        )
    } else {
        ErrorState(error = error, onRetry = onRun, modifier = modifier, onSignIn = onSignIn)
    }
}

/** A failed run above the result from before. The [oldQuery] is the one of the result, if it is another one. */
@Composable
public fun OldResultNotice(
    problem: StackError,
    oldQuery: String?,
    onRun: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        ErrorCard(
            error = problem,
            onRetry = onRun.takeUnless { problem is StackError.QueryFailed },
            onSignIn = onSignIn,
            maxLines = MAX_MESSAGE_LINES,
        )
        if (oldQuery != null) OldResultNote(oldQuery)
    }
}

/** The result from before is of another [query] than the one in the editor. */
@Composable
public fun OldResultNote(
    query: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(R.string.queryview_old_result, remember(query) { visibleQuery(query) }),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** A run whose result from before is still visible. */
@Composable
public fun RunProgress(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.queryview_running)
    LinearWavyProgressIndicator(modifier.fillMaxWidth().semantics { contentDescription = description })
}
