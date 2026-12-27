package org.dr460nf1r3.dragoneye.feature.notifications.permission

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.component.BUTTON_HEIGHT
import org.dr460nf1r3.dragoneye.feature.notifications.component.Notice
import org.dr460nf1r3.dragoneye.feature.notifications.component.NoticeCard

@Composable
internal fun PermissionCard(
    isRefused: Boolean,
    onAsk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hint = if (isRefused) R.string.notifications_refused_hint else R.string.notifications_blocked_hint
    val button = if (isRefused) R.string.notifications_system_settings else R.string.notifications_allow
    NoticeCard(
        notice =
            Notice(
                severity = Severity.WARNING,
                title = stringResource(R.string.notifications_blocked),
                text = stringResource(hint),
            ),
        modifier = modifier,
    ) {
        Button(onAsk, Modifier.heightIn(min = BUTTON_HEIGHT)) { Text(stringResource(button)) }
    }
}
