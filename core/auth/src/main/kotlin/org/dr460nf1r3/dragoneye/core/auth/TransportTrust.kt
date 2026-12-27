package org.dr460nf1r3.dragoneye.core.auth

import javax.net.ssl.X509TrustManager

public interface TransportTrust {
    /** The certificate authorities of the system, and with [includesUserStore] also those that the user installed. */
    public fun trustManager(includesUserStore: Boolean): X509TrustManager
}
