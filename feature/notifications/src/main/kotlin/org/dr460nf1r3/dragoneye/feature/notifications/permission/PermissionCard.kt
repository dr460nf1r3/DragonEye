package org.dr460nf1r3.dragoneye.feature.notifications.permission

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.notifications.R

@Composable
internal fun PermissionCard(
    isRefused: Boolean,
    onAsk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hint = if (isRefused) R.string.notifications_refused_hint else R.string.notifications_blocked_hint
    val button = if (isRefused) R.string.notifications_system_settings else R.string.notifications_allow
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(R.string.notifications_blocked),
        explanation = stringResource(hint),
        modifier = modifier,
    ) {
        Button(onAsk) { Text(stringResource(button)) }
    }
}
