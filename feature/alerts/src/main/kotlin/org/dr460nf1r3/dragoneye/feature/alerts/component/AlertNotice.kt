package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.state.KeptNotice
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

/** Why the last refresh failed. It has the age of the alerts if they are not current. */
@Composable
internal fun AlertNotice(
    loaded: AlertFeed.State.Loaded,
    onRefresh: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    loaded.problem?.let { problem ->
        KeptNotice(
            error = problem,
            readAt = loaded.time.readAt.takeIf { loaded.time.isOutdated },
            onRetry = onRefresh,
            onSignIn = onSignIn,
            modifier = modifier,
        )
    }
}
