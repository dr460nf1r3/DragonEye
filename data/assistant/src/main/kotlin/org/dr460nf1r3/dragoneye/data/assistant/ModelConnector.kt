package org.dr460nf1r3.dragoneye.data.assistant

import okhttp3.Call
import okhttp3.ConnectionSpec
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelTrust
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import java.io.IOException
import java.security.cert.CertificateException
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.X509TrustManager
import kotlin.time.Duration

/**
 * The clients are new ones, so no profile shares its certificates or its connections with a model server. No client
 * follows a redirect, because the key would go with it.
 */
internal class ModelConnector(
    private val trust: ModelTrust,
    /** The longest time without a byte of the server. */
    private val silence: Duration,
) {
    private val systemClient by lazy { clientFor(includesUserStore = false) }
    private val userClient by lazy { clientFor(includesUserStore = true) }

    fun callOf(
        connection: ModelConnection,
        request: Request,
    ): SentCall {
        val client = if (connection.areUserCertificatesTrusted) userClient else systemClient
        return SentCall(client.newCall(request))
    }

    private fun clientFor(includesUserStore: Boolean) = clientWith(trust.trustManager(includesUserStore))

    private fun clientWith(authorities: X509TrustManager) =
        OkHttpClient
            .Builder()
            .sslSocketFactory(tlsWith(authorities).socketFactory, authorities)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .readTimeout(silence)
            .build()

    private fun tlsWith(authorities: X509TrustManager) =
        SSLContext.getInstance("TLS").apply { init(null, arrayOf(authorities), null) }

    /** Knows if the server can have the request, which tells a broken answer from a server that is not there. */
    class SentCall(
        private val call: Call,
    ) : EventListener(),
        Call by call {
        @Volatile
        private var isSent = false

        init {
            call.addEventListener(this)
        }

        override fun requestHeadersEnd(
            call: Call,
            request: Request,
        ) {
            isSent = true
        }

        fun failureOf(exception: IOException): ModelFailure =
            when {
                exception is AnswerTooLargeException -> ModelFailure.Unreadable
                exception.isAboutCertificate() -> ModelFailure.UntrustedCertificate
                isSent -> ModelFailure.Interrupted
                else -> ModelFailure.Unreachable
            }

        // OkHttp tries each address of a host and keeps the failures of the others next to the first one.
        private fun Throwable.isAboutCertificate(): Boolean =
            this is CertificateException || this is SSLPeerUnverifiedException ||
                (listOfNotNull(cause) + suppressed).any { it.isAboutCertificate() }
    }
}
