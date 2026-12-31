package org.dr460nf1r3.dragoneye.core.device.network

import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelTrust
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import java.security.KeyStore
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/** Android gives an app only the authorities of the system, unless it asks for the store with all authorities. */
internal class AndroidTransportTrust(
    private val allAuthorities: () -> KeyStore = { KeyStore.getInstance("AndroidCAStore").apply { load(null) } },
) : TransportTrust,
    ModelTrust {
    override fun trustManager(includesUserStore: Boolean): X509TrustManager {
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        factory.init(if (includesUserStore) allAuthorities() else null)
        return factory.trustManagers.filterIsInstance<X509TrustManager>().first()
    }
}
