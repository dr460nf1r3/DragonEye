package org.dr460nf1r3.dragoneye.core.model

/** The default network of the phone. The [id] tells two networks with the same [state] apart. */
public data class NetworkLink(
    val state: NetworkState,
    val id: Long? = null,
)
