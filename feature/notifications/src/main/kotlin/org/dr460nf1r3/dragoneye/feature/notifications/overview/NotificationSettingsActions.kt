package org.dr460nf1r3.dragoneye.feature.notifications.overview

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor

/** What the user can do on the screen. A preview and a picture need none of it. */
internal data class NotificationSettingsActions(
    val onBack: () -> Unit = {},
    val onEditProfile: () -> Unit = {},
    val onAskPermission: () -> Unit = {},
    val onRegisterAgain: () -> Unit = {},
    val onChoose: (PushChoice) -> Unit = {},
    val onChooseDistributor: (PushDistributor) -> Unit = {},
    val onChoosePeriod: (Int) -> Unit = {},
    val onReloadReceivers: () -> Unit = {},
    val onChooseAllReceivers: () -> Unit = {},
    val onToggleReceiver: (String) -> Unit = {},
    val onChangeMatchers: (List<LabelMatcher>) -> Unit = {},
    val onChangeRules: ((NotificationRules) -> NotificationRules) -> Unit = {},
    val onForgetProblem: () -> Unit = {},
)
