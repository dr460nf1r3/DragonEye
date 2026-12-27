package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.component.BUTTON_HEIGHT
import org.dr460nf1r3.dragoneye.feature.notifications.component.NoticeCard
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
    val isIncomplete = status is PushStatus.Failed || status == PushStatus.Registering
    val isProfileWrong =
        status == PushStatus.NoAlertmanager || (status as? PushStatus.Failed)?.problem == PushProblem.RELAY_REFUSED
    NoticeCard(
        notice = settings.notice(zone),
        modifier = modifier,
        content =
            if (isIncomplete || isProfileWrong) {
                {
                    if (isIncomplete) {
                        Button(actions.onRegisterAgain, Modifier.heightIn(min = BUTTON_HEIGHT)) {
                            Text(stringResource(R.string.notifications_try_again))
                        }
                    }
                    if (isProfileWrong) {
                        OutlinedButton(actions.onEditProfile, Modifier.heightIn(min = BUTTON_HEIGHT)) {
                            Text(stringResource(R.string.notifications_open_profile))
                        }
                    }
                }
            } else {
                null
            },
    )
}
