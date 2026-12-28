package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.VisibleSizes
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * One message above or between other content. A screen reader speaks only the message when it changes. The [content] is
 * what the user can do about it.
 */
@Composable
public fun NoticeCard(
    severity: Severity,
    title: String,
    explanation: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    content: (@Composable () -> Unit)? = null,
) {
    val container = MaterialTheme.colorScheme.containerOf(severity)
    val spacing = MaterialTheme.spacing
    Surface(
        color = container.color,
        contentColor = container.onColor,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.markGap),
            modifier = Modifier.padding(spacing.cardPadding),
        ) {
            StatusMark(severity, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.itemGap), modifier = Modifier.weight(1f)) {
                Message(title, explanation, maxLines)
                content?.let { action -> VisibleSizes(action) }
            }
        }
    }
}

@Composable
private fun Message(
    title: String,
    explanation: String,
    maxLines: Int,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap),
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** An [error] next to content that is still useful. Without [onRetry] it only has a button if a login can help. */
@Composable
public fun ErrorCard(
    error: StackError,
    onRetry: (() -> Unit)?,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = error.message().title,
    explanation: String = error.message().explanation,
    maxLines: Int = Int.MAX_VALUE,
) {
    val action: @Composable () -> Unit = { ErrorAction(error = error, onRetry = onRetry ?: {}, onSignIn = onSignIn) }
    val hasAction = onRetry != null || error == StackError.SignedOut || error == StackError.LocalNetworkBlocked
    NoticeCard(
        severity = error.severity,
        title = title,
        explanation = explanation,
        modifier = modifier,
        maxLines = maxLines,
        content = action.takeIf { hasAction },
    )
}

@PreviewLightDark
@Composable
private fun ErrorCardPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        ErrorCard(error = StackError.Unreachable, onRetry = {}, onSignIn = {})
    }
}
