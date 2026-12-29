package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.layout.itemMotion
import org.dr460nf1r3.dragoneye.core.ui.state.KeptNotice
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.RefusedStarNotice

private const val NOTICE = "notice"

/** What the user must know about the dashboard as a whole. */
internal fun LazyListScope.notices(
    state: DashboardState.Content,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier,
) {
    state.refusedStar?.let { refused ->
        item(key = "star", contentType = NOTICE) {
            RefusedStarNotice(
                refused = refused,
                onRetry = { onAction(DashboardAction.Star(refused.isStarred)) },
                onSignIn = { onAction(DashboardAction.SignIn) },
                modifier = Modifier.itemMotion(this).then(modifier),
            )
        }
    }
    state.problem?.let { problem ->
        item(key = "problem", contentType = NOTICE) {
            KeptNotice(
                error = problem,
                readAt = state.time?.readAt,
                onRetry = { onAction(DashboardAction.Refresh) },
                onSignIn = { onAction(DashboardAction.SignIn) },
                modifier = Modifier.itemMotion(this).then(modifier),
            )
        }
    }
    if (state.snapshot != null && state.problem != null) {
        item(key = "fixed", contentType = "text") {
            Text(
                text = stringResource(R.string.dashboards_saved_choices),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier,
            )
        }
    }
    items(state.notices.toList(), key = { "notice/$it" }, contentType = { NOTICE }) { UnreadPart(it, modifier) }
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
