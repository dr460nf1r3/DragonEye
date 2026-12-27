package org.dr460nf1r3.dragoneye.core.device

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.util.TimeZone

class DeviceModuleTest {
    private val original = TimeZone.getDefault()

    @After
    fun restoreZone() {
        TimeZone.setDefault(original)
    }

    @Test
    fun `the clock has the time zone of the phone because a dashboard without a zone uses it`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kathmandu"))

        assertEquals(ZoneId.of("Asia/Kathmandu"), DeviceModule.clock().zone)
    }
}
