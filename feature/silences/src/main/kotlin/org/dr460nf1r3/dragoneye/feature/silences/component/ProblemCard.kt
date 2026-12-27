package org.dr460nf1r3.dragoneye.feature.silences.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorAction
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf

/** An error next to content that stays useful. Without [onRetry] there is only a button if a login can help. */
@Composable
internal fun ProblemCard(
    error: StackError,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val look = MaterialTheme.colorScheme.containerOf(error.severity)
    val message = error.message()
    Card(
        colors = CardDefaults.cardColors(containerColor = look.color, contentColor = look.onColor),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Text(message.title, style = MaterialTheme.typography.titleMediumEmphasized)
            Text(message.explanation)
            if (onRetry != null || error == StackError.SignedOut || error == StackError.LocalNetworkBlocked) {
                ErrorAction(error, onRetry = onRetry ?: {}, onSignIn = onSignIn)
            }
        }
    }
}
