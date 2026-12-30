package org.dr460nf1r3.dragoneye.feature.logs.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.logs.LogGap
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.address.DocumentationPage
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsActions

/** Says why lines can be missing at this place of the list. */
@Composable
internal fun GapNotice(
    reason: LogGap.Reason,
    modifier: Modifier = Modifier,
) {
    val title =
        when (reason) {
            is LogGap.Reason.Dropped -> {
                pluralStringResource(
                    id = R.plurals.logs_dropped,
                    count = reason.count,
                    reason.count,
                )
            }

            LogGap.Reason.SameTime, LogGap.Reason.Skipped -> {
                stringResource(R.string.logs_gap)
            }
        }
    val hint =
        when (reason) {
            is LogGap.Reason.Dropped -> R.string.logs_dropped_hint
            LogGap.Reason.SameTime -> R.string.logs_gap_hint
            LogGap.Reason.Skipped -> R.string.logs_skipped_hint
        }
    NoticeCard(
        severity = Severity.WARNING,
        title = title,
        explanation = stringResource(hint),
        modifier = modifier,
    )
}

/** Says why the live tail ended without the user, and what helps. */
@Composable
internal fun LiveEnd(
    end: TailEnd,
    actions: LogsActions,
    modifier: Modifier = Modifier,
) {
    when (end) {
        TailEnd.TimeIsUp -> {}

        TailEnd.TooManyTails -> {
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.logs_live_too_many),
                explanation = stringResource(R.string.logs_live_too_many_hint),
                modifier = modifier,
            ) {
                FirstButton(stringResource(R.string.logs_live_again), actions.onRetryLive)
            }
        }

        TailEnd.NoWebSocket -> {
            val addresses = addressOpener()
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.logs_live_blocked),
                explanation = stringResource(R.string.logs_live_blocked_hint),
                modifier = modifier,
            ) {
                FirstButton(
                    text = stringResource(R.string.logs_live_documentation),
                    onClick = { addresses.open(DocumentationPage.LIVE_LOGS) },
                )
            }
        }

        is TailEnd.Failed -> {
            ErrorCard(
                error = end.error,
                onRetry = actions.onRetryLive.takeUnless { end.error is StackError.QueryFailed },
                onSignIn = actions.links.common.onSignIn,
                modifier = modifier,
                title = stringResource(R.string.logs_live_ended),
            )
        }
    }
}
