package org.dr460nf1r3.dragoneye.core.kept

import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import java.time.Clock

/** What each feed needs to know about the phone and its users. */
public data class FeedConditions(
    public val network: DeviceNetwork,
    public val owners: ProfileOwners,
    public val clock: Clock,
)
