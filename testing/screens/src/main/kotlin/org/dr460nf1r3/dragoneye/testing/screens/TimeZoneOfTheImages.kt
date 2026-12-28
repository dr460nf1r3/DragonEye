package org.dr460nf1r3.dragoneye.testing.screens

import org.junit.rules.ExternalResource
import java.time.ZoneOffset
import java.util.TimeZone

/** An image has the times of the watch, which depend on the place of the computer. */
class TimeZoneOfTheImages : ExternalResource() {
    private val before = TimeZone.getDefault()

    override fun before() {
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneOffset.UTC))
    }

    override fun after() {
        TimeZone.setDefault(before)
    }
}
