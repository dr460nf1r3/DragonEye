package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Profile

internal data class PushUser(
    val profile: Profile,
    val state: ProfileNotifications,
)
