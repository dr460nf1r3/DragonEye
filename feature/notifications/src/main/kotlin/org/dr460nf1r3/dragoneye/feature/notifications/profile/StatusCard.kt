package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.overview.NotificationSettingsActions
import java.time.ZoneId

/** Says whether the alerts of a profile reach this phone, and what the user can do if they do not. */
@Composable
internal fun StatusCard(
    settings: ProfileSettings,
    zone: ZoneId,
    actions: NotificationSettingsActions,
    modifier: Modifier = Modifier,
) {
    val status = settings.status
    val hasFailed = status is PushStatus.Failed && !settings.isDistributorMissing
    val isIncomplete = hasFailed || status == PushStatus.Registering
    val isProfileWrong =
        status == PushStatus.NoAlertmanager || (status as? PushStatus.Failed)?.problem == PushProblem.RELAY_REFUSED
    val notice = settings.notice(zone)
    val buttons: @Composable () -> Unit = {
        ChipRow {
            if (isIncomplete) {
                Button(actions.onRegisterAgain) { Text(stringResource(R.string.notifications_try_again)) }
            }
            if (isProfileWrong) {
                OutlinedButton(
                    onClick = actions.onEditProfile,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalContentColor.current),
                    border = ButtonDefaults.outlinedButtonBorder().copy(brush = SolidColor(LocalContentColor.current)),
                ) {
                    Text(stringResource(R.string.notifications_open_profile))
                }
            }
        }
    }
    NoticeCard(
        severity = notice.severity,
        title = notice.title,
        explanation = notice.text,
        modifier = modifier,
        content = buttons.takeIf { isIncomplete || isProfileWrong },
    )
}
