package org.dr460nf1r3.dragoneye.core.assistant.connection

import javax.net.ssl.X509TrustManager

/** The certificates of the phone for the connection to a model server. */
public fun interface ModelTrust {
    /** The certificate authorities of the system, and with [includesUserStore] also those that the user installed. */
    public fun trustManager(includesUserStore: Boolean): X509TrustManager
}
