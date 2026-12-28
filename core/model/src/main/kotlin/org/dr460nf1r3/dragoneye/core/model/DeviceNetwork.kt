package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.StateFlow

/**
 * The default network of the phone. It explains a request that failed and starts a new attempt. It never decides that
 * data is current, because a server in the home network works without internet.
 */
public interface DeviceNetwork {
    public val link: StateFlow<NetworkLink>
}
