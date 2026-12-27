package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf

/** Says what does not work above content that is still useful. */
@Composable
internal fun ProblemBanner(
    error: StackError,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = error.message().title,
    explanation: String = error.message().explanation,
) {
    Notice(severity = error.severity, title = title, explanation = explanation, modifier = modifier) {
        ErrorAction(error = error, onRetry = onRetry, onSignIn = onSignIn)
    }
}

@Composable
internal fun Notice(
    severity: Severity,
    title: String,
    explanation: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val container = MaterialTheme.colorScheme.containerOf(severity)
    Surface(
        color = container.color,
        contentColor = container.onColor,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            StatusMark(severity, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(explanation, style = MaterialTheme.typography.bodyMedium)
                content()
            }
        }
    }
}
