package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf

/** An error next to entries that are still useful. */
@Composable
internal fun HistoryProblem(
    error: StackError,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = MaterialTheme.colorScheme.containerOf(error.severity)
    val message = error.message()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = container.color,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        ListItem(
            leadingContent = { StatusMark(error.severity, contentDescription = null) },
            supportingContent = {
                Column {
                    Text(message.explanation)
                    ErrorAction(
                        error = error,
                        onRetry = onRetry,
                        onSignIn = onSignIn,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            colors =
                ListItemDefaults.colors(
                    containerColor = Color.Transparent,
                    contentColor = container.onColor,
                    supportingContentColor = container.onColor,
                ),
        ) {
            Text(message.title, style = MaterialTheme.typography.titleMediumEmphasized)
        }
    }
}
