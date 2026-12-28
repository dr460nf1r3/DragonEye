package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.kept.FeedConditions
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import java.time.Clock

fun feedConditions(
    clock: Clock,
    network: DeviceNetwork = FakeDeviceNetwork(),
    owners: ProfileOwners = FakeProfileOwners(),
): FeedConditions = FeedConditions(network, owners, clock)

/** Each profile belongs to the user of the [sessions]. */
fun feedConditions(
    clock: Clock,
    network: DeviceNetwork,
    sessions: Sessions,
): FeedConditions = FeedConditions(network, FakeProfileOwners(sessions), clock)
