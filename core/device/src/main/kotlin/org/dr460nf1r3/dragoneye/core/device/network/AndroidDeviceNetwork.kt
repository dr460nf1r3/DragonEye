package org.dr460nf1r3.dragoneye.core.device.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.NetworkLink
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import kotlin.time.Duration.Companion.seconds

private val REGISTRATION_TIME = 1.seconds

/** Follows the default network for as long as the process lives, so create only one of it. */
internal class AndroidDeviceNetwork(
    context: Context,
    scope: CoroutineScope,
) : DeviceNetwork {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    // Android calls back only if there is a network, so the state before the first call matters. Android also reports
    // no loss of a network that ended before it handled the registration, so the state is checked again after it.
    private val current =
        MutableStateFlow(
            connectivity.activeNetwork?.let { NetworkLink(NetworkState.CONNECTED, it.networkHandle) }
                ?: NetworkLink(NetworkState.NONE),
        )
    override val link: StateFlow<NetworkLink> = current.asStateFlow()

    init {
        connectivity.registerDefaultNetworkCallback(Watcher())
        scope.launch {
            delay(REGISTRATION_TIME)
            val known = current.value
            if (connectivity.activeNetwork == null) {
                current.compareAndSet(expect = known, update = NetworkLink(NetworkState.NONE))
            }
        }
    }

    /** Android calls it from one thread and in order. */
    private inner class Watcher : ConnectivityManager.NetworkCallback() {
        private var isSignInPage = false
        private var isBlocked = false

        override fun onAvailable(network: Network) {
            isSignInPage = false
            isBlocked = false
            show(network)
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            isSignInPage = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
            show(network)
        }

        override fun onBlockedStatusChanged(
            network: Network,
            blocked: Boolean,
        ) {
            isBlocked = blocked
            show(network)
        }

        override fun onLost(network: Network) {
            current.value = NetworkLink(NetworkState.NONE)
        }

        private fun show(network: Network) {
            val state =
                when {
                    isBlocked -> NetworkState.BLOCKED
                    isSignInPage -> NetworkState.SIGN_IN_PAGE
                    else -> NetworkState.CONNECTED
                }
            current.value = NetworkLink(state, network.networkHandle)
        }
    }
}
