package org.dr460nf1r3.dragoneye.core.device.network

import android.Manifest
import android.app.Application
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AndroidLocalNetworkAccessTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val access = AndroidLocalNetworkAccess(application)

    @Test
    fun `without the permission only a host of the local network is blocked`() =
        runTest {
            assertEquals(true, access.isBlocked("192.168.1.5"))
            assertEquals(false, access.isBlocked("203.0.113.1"))
        }

    @Test
    fun `nothing is blocked with the permission`() =
        runTest {
            shadowOf(application).grantPermissions(Manifest.permission.ACCESS_LOCAL_NETWORK)

            assertEquals(false, access.isBlocked("192.168.1.5"))
        }

    @Test
    @Config(sdk = [36])
    fun `Android 16 does not have the permission`() =
        runTest {
            assertEquals(false, access.isBlocked("192.168.1.5"))
        }
}
