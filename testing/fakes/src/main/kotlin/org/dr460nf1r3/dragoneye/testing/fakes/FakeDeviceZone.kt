package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import java.time.ZoneId
import java.time.ZoneOffset

/** Set [zone] for a user that travels. */
class FakeDeviceZone(
    var zone: ZoneId = ZoneOffset.UTC,
) : DeviceZone {
    override fun current(): ZoneId = zone
}
