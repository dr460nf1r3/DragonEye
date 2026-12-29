package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.NetworkLink
import org.dr460nf1r3.dragoneye.core.model.NetworkState

class FakeDeviceNetwork(
    state: NetworkState = NetworkState.CONNECTED,
) : DeviceNetwork {
    override val link = MutableStateFlow(NetworkLink(state, id = 0))

    /** Another network takes the place of the one before. */
    fun change(state: NetworkState) {
        link.value = NetworkLink(state, id = (link.value.id ?: 0) + 1)
    }
}
