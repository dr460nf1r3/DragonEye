package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

/** One message above or between other content. */
@Composable
internal fun MessageRow(
    severity: Severity,
    title: String,
    explanation: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val (color, onColor) = MaterialTheme.colorScheme.containerOf(severity)
    ListItem(
        supportingContent = {
            Column {
                Text(explanation)
                content()
            }
        },
        leadingContent = { StatusMark(severity, contentDescription = null) },
        colors =
            ListItemDefaults.colors(
                containerColor = color,
                contentColor = onColor,
                supportingContentColor = onColor,
            ),
        modifier = modifier.clip(MaterialTheme.shapes.large).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
    }
}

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
        MessageRow(
            severity = problem.severity,
            title = message.title,
            explanation = if (loaded.updatedAt == loaded.now) message.explanation else age,
            modifier = modifier,
        ) {
            ErrorAction(error = problem, onRetry = onRefresh, onSignIn = onSignIn)
        }
    }
}
