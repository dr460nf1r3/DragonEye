package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SnapshotNotice

private const val NOTICE = "notice"

/** What the user must know about the dashboard as a whole. */
internal fun LazyListScope.notices(
    state: DashboardState.Content,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier,
) {
    if (state.snapshot != null) {
        item(key = "snapshot", contentType = NOTICE) {
            SnapshotNotice(state.snapshot, modifier)
        }
    }
    items(state.notices.toList(), key = { "notice/$it" }, contentType = { NOTICE }) { UnreadPart(it, modifier) }
    if (state.problem != null && state.snapshot == null) {
        item(key = "problem", contentType = NOTICE) {
            ErrorCard(
                error = state.problem,
                onRetry = { onAction(DashboardAction.Refresh) },
                onSignIn = { onAction(DashboardAction.SignIn) },
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun UnreadPart(
    notice: DashboardNotice,
    modifier: Modifier = Modifier,
) {
    val (title, explanation) =
        when (notice) {
            DashboardNotice.SIMPLIFIED_SECTIONS -> {
                R.string.dashboards_simplified to R.string.dashboards_simplified_hint
            }

            DashboardNotice.MISSING_SHARED_VARIABLES -> {
                R.string.dashboards_shared_missing to R.string.dashboards_shared_missing_hint
            }

            DashboardNotice.TOO_MANY_PANELS -> {
                R.string.dashboards_many_panels to R.string.dashboards_many_panels_hint
            }

            DashboardNotice.TOO_MANY_COPIES -> {
                R.string.dashboards_many_copies to R.string.dashboards_many_copies_hint
            }
        }
    NoticeCard(
        severity = Severity.INFO,
        title = stringResource(title),
        explanation = stringResource(explanation),
        modifier = modifier,
    )
}
