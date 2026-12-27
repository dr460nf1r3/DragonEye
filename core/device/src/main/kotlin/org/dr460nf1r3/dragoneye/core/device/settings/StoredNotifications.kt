package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationRules
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications

@Serializable
internal data class StoredNotifications(
    val rules: NotificationRules = NotificationRules(),
    val profiles: Map<ProfileId, ProfileNotifications> = emptyMap(),
)
