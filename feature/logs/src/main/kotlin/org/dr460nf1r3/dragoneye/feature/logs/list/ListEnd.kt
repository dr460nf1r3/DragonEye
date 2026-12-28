package org.dr460nf1r3.dragoneye.feature.logs.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.logs.run.LogResult
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsActions

/** Loads the older lines when the user comes to it, or says why the list ends here. */
@Composable
internal fun ListEnd(
    result: LogResult,
    answer: LogResult.Answer,
    actions: LogsActions,
    modifier: Modifier = Modifier,
) {
    val problem = result.olderProblem
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth().padding(top = MaterialTheme.spacing.partGap),
    ) {
        when {
            problem != null -> {
                ErrorCard(
                    error = problem,
                    onRetry = actions.onLoadOlder,
                    onSignIn = actions.links.common.onSignIn,
                    title = stringResource(R.string.logs_older_failed),
                )
            }

            answer.hasOlder -> {
                OlderLines(answer, isRunning = result.isRunning, onLoad = actions.onLoadOlder)
            }

            answer.paging.isFull -> {
                NoticeCard(
                    severity = Severity.INFO,
                    title = stringResource(R.string.logs_full),
                    explanation = stringResource(R.string.logs_full_hint),
                )
            }

            else -> {
                Text(
                    text = stringResource(R.string.logs_end),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// A new page or the end of another run asks again, because this element can still be visible then.
@Composable
private fun OlderLines(
    answer: LogResult.Answer,
    isRunning: Boolean,
    onLoad: () -> Unit,
) {
    val currentOnLoad by rememberUpdatedState(onLoad)
    SideEffect(answer, isRunning) { if (!isRunning) currentOnLoad() }
    LoadingIndicator()
}
