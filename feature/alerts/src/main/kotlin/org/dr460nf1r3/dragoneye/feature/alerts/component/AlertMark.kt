package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.look.look
import org.dr460nf1r3.dragoneye.core.look.title
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.feature.alerts.R

private val MARK_SIZE = 40.dp

/** The severity at the start of the row of an [alert], or an action that runs in its place. */
@Composable
internal fun AlertMark(
    alert: Alert,
    isRunning: Boolean,
) {
    if (isRunning) {
        RunningMark(Modifier.size(MARK_SIZE))
    } else {
        StatusMark(
            severity = alert.severity.look,
            contentDescription = stringResource(alert.severity.title),
            size = MARK_SIZE,
        )
    }
}

@Composable
internal fun RunningMark(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.alerts_running)
    LoadingIndicator(modifier.semantics { contentDescription = description })
}
