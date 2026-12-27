package org.dr460nf1r3.dragoneye.core.dashboard

import java.time.ZoneId

/** The time zone of the phone at the moment of the call, because the user can travel while the app runs. */
public fun interface DeviceZone {
    public fun current(): ZoneId
}
