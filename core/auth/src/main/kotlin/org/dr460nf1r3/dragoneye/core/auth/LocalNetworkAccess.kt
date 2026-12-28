package org.dr460nf1r3.dragoneye.core.auth

public interface LocalNetworkAccess {
    /** True if [host] is in the local network and the user did not grant the permission for it. */
    public suspend fun isBlocked(host: String): Boolean
}
