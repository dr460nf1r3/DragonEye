package org.dr460nf1r3.dragoneye.core.device

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset
import java.util.TimeZone

class DeviceModuleTest {
    private val original = TimeZone.getDefault()

    @After
    fun restoreZone() {
        TimeZone.setDefault(original)
    }

    @Test
    fun `the clock has no zone of the phone, because it would keep the one from the start of the app`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kathmandu"))

        assertEquals(ZoneOffset.UTC, DeviceModule.clock().zone)
    }
}
