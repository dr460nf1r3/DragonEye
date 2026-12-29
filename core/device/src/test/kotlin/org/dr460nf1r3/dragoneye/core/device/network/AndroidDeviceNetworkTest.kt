package org.dr460nf1r3.dragoneye.core.device.network

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.test.TestScope
import org.dr460nf1r3.dragoneye.core.model.NetworkLink
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
class AndroidDeviceNetworkTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val connectivity = shadowOf(application.getSystemService(ConnectivityManager::class.java))
    private val wifi = ShadowNetwork.newInstance(1)
    private val scope = TestScope()
    private val mobile = ShadowNetwork.newInstance(2)

    @Test
    fun `airplane mode is known before Android calls back`() {
        connectivity.setDefaultNetworkActive(false)
        connectivity.setActiveNetworkInfo(null)

        assertEquals(NetworkLink(NetworkState.NONE), AndroidDeviceNetwork(application, scope).link.value)
    }

    /** Android calls back only if there is a network, so it never reports this loss. */
    @Test
    fun `sees a network that ended while the app registered for it`() {
        val network = AndroidDeviceNetwork(application, scope)
        assertEquals(NetworkState.CONNECTED, network.link.value.state)

        connectivity.networkCallbacks.clear()
        connectivity.setDefaultNetworkActive(false)
        connectivity.setActiveNetworkInfo(null)
        scope.testScheduler.advanceTimeBy(2.seconds)

        assertEquals(NetworkLink(NetworkState.NONE), network.link.value)
    }

    @Test
    fun `gives each state of the default network`() {
        val network = AndroidDeviceNetwork(application, scope)
        val android = connectivity.networkCallbacks.single()
        val seen = mutableListOf<NetworkState>()

        fun after(call: ConnectivityManager.NetworkCallback.() -> Unit) {
            android.call()
            seen += network.link.value.state
        }
        after { onAvailable(wifi) }
        after { onCapabilitiesChanged(wifi, capabilities(isSignInPage = true)) }
        after { onCapabilitiesChanged(wifi, capabilities()) }
        after { onBlockedStatusChanged(wifi, true) }
        after { onAvailable(mobile) }
        after { onLost(mobile) }

        val expected =
            listOf(
                NetworkState.CONNECTED,
                NetworkState.SIGN_IN_PAGE,
                NetworkState.CONNECTED,
                NetworkState.BLOCKED,
                NetworkState.CONNECTED,
                NetworkState.NONE,
            )
        assertEquals(expected, seen)
    }

    /** A screen reads again after a change, also from one working network to another. */
    @Test
    fun `another network is another link`() {
        val network = AndroidDeviceNetwork(application, scope)
        val android = connectivity.networkCallbacks.single()
        val links =
            listOf<Network>(wifi, mobile).map { next ->
                android.onAvailable(next)
                network.link.value
            }

        assertNotEquals(links.first(), links.last())
    }

    private fun capabilities(isSignInPage: Boolean = false): NetworkCapabilities {
        val capabilities = ShadowNetworkCapabilities.newInstance()
        if (isSignInPage) shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        return capabilities
    }
}
