package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingLines
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingRuns
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.logs.R

private val BUTTON_HEIGHT = 48.dp

/** Loads more lines in this [direction], or says why the list ends here. */
@Composable
internal fun SurroundingEnd(
    direction: Direction,
    end: SurroundingResult.End,
    lines: SurroundingLines,
    actions: SurroundingActions,
    modifier: Modifier = Modifier,
) {
    val isNewer = direction == Direction.FORWARD
    val paging = if (isNewer) lines.newer else lines.older
    val problem = end.problem
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth().heightIn(min = BUTTON_HEIGHT)) {
        when {
            problem != null -> {
                ErrorCard(
                    error = problem,
                    onRetry = { actions.onLoad(direction) },
                    onSignIn = actions.onSignIn,
                    title =
                        stringResource(
                            if (isNewer) R.string.logs_surrounding_newer_failed else R.string.logs_older_failed,
                        ),
                )
            }

            end.isLoading -> {
                LoadingIndicator()
            }

            paging.next != null -> {
                OtherButton(
                    text =
                        stringResource(
                            if (isNewer) {
                                R.string.logs_surrounding_load_newer
                            } else {
                                R.string.logs_surrounding_load_older
                            },
                        ),
                    onClick = { actions.onLoad(direction) },
                )
            }

            paging.isFull -> {
                NoticeCard(
                    severity = Severity.INFO,
                    title = stringResource(R.string.logs_full),
                    explanation = stringResource(R.string.logs_surrounding_full_hint),
                )
            }

            else -> {
                Text(
                    text = lines.endText(isNewer),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun SurroundingLines.endText(isNewer: Boolean): String {
    val days = SurroundingRuns.REACH.toDays().toInt()
    return when {
        !isNewer -> pluralStringResource(id = R.plurals.logs_surrounding_no_older_in, count = days, days)
        isUntilNow -> stringResource(R.string.logs_surrounding_no_newer)
        else -> pluralStringResource(id = R.plurals.logs_surrounding_no_newer_in, count = days, days)
    }
}
