package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.age
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

/** Why the last refresh failed, and the age of the alerts that the screen still shows. */
@Composable
internal fun StaleMessage(
    loaded: AlertFeed.State.Loaded,
    time: ShownTime,
    onRefresh: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    loaded.problem?.let { problem ->
        val message = problem.message()
        val age = stringResource(R.string.alerts_stale, message.explanation, time.age(loaded.updatedAt))
        NoticeCard(
            severity = problem.severity,
            title = message.title,
            explanation = if (loaded.updatedAt == loaded.now) message.explanation else age,
            modifier = modifier,
        ) {
            ErrorAction(error = problem, onRetry = onRefresh, onSignIn = onSignIn)
        }
    }
}
