package org.dr460nf1r3.dragoneye.core.model

/** What Android knows about the network of the app. Only the answer of a request says if a server is reachable. */
public enum class NetworkState {
    /** For example in airplane mode. */
    NONE,

    /** The network lets nothing through before a login on its web page. */
    SIGN_IN_PAGE,

    /** Android refuses the network to the app, for example to save data. */
    BLOCKED,
    CONNECTED,
}
