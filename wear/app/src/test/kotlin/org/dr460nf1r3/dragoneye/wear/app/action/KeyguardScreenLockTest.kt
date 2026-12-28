package org.dr460nf1r3.dragoneye.wear.app.action

import android.app.KeyguardManager
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class KeyguardScreenLockTest {
    private val context = RuntimeEnvironment.getApplication()
    private val keyguard = shadowOf(context.getSystemService(KeyguardManager::class.java))
    private val lock = KeyguardScreenLock(context)

    @Test
    fun `tells the phone whether somebody unlocked the watch`() {
        assertEquals("everybody can use it", WatchLock.NOT_SET_UP, lock.state())

        keyguard.setIsDeviceSecure(true)
        assertEquals(WatchLock.UNLOCKED, lock.state())

        keyguard.setIsDeviceLocked(true)
        assertEquals(WatchLock.LOCKED, lock.state())
    }
}
