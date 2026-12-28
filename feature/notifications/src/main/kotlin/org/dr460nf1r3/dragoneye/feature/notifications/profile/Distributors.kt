package org.dr460nf1r3.dragoneye.feature.notifications.profile

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor

internal data class Distributors(
    val installed: List<PushDistributor>,
    val current: PushDistributor?,
)
