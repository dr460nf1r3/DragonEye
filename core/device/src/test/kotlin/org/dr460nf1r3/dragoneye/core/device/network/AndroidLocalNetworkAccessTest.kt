package org.dr460nf1r3.dragoneye.core.device.network

import android.Manifest
import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
class AndroidLocalNetworkAccessTest {
    private val application: Application = RuntimeEnvironment.getApplication()

    @Test
    fun `without the permission a name with a private address is blocked`() {
        val local =
            listOf(
                "10.0.0.1",
                "172.16.0.1",
                "192.168.1.5",
                "169.254.0.1",
                "100.64.0.1",
                "100.127.0.1",
                "fe80::1",
                "fd00::1",
            )
        val other =
            listOf(
                "127.0.0.1",
                "::1",
                "172.32.0.1",
                "192.169.0.1",
                "100.63.0.1",
                "100.128.0.1",
                "203.0.113.1",
                "2001:db8::1",
            )

        val blocked = (local + other).filter { accessFor(it).isBlocked("grafana.example.org") }

        assertEquals(local, blocked)
    }

    @Test
    fun `a name of the local network is blocked without an address`() {
        val access = AndroidLocalNetworkAccess(application) { throw UnknownHostException(it) }

        assertEquals(true, access.isBlocked("nas.local"))
        assertEquals(false, access.isBlocked("grafana.example.org"))
    }

    @Test
    fun `nothing is blocked with the permission`() {
        shadowOf(application).grantPermissions(Manifest.permission.ACCESS_LOCAL_NETWORK)

        assertEquals(false, accessFor("192.168.1.5").isBlocked("grafana.example.org"))
    }

    @Test
    @Config(sdk = [36])
    fun `Android 16 does not have the permission`() {
        assertEquals(false, accessFor("192.168.1.5").isBlocked("grafana.example.org"))
    }

    private fun accessFor(address: String) =
        AndroidLocalNetworkAccess(application) { listOf(InetAddress.getByName(address)) }
}
