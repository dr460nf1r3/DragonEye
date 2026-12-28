package org.dr460nf1r3.dragoneye.core.auth.http

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import okhttp3.Call
import okhttp3.ConnectionSpec
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import okhttp3.coroutines.executeAsync
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.io.IOException
import java.net.HttpURLConnection
import java.security.cert.CertificateException
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * Connects to a server with HTTPS only, and with the certificates that the profile trusts.
 * The state of the network explains a failure and refuses a write that has no way out. It never stops a read.
 * It checks the permission for the local network only after a failure, because a VPN can reach a private address
 * without it.
 * OkHttp tries each address of a host, throws the first failure and suppresses the failures of the other addresses.
 * The kind of an error thus comes from all of them.
 */
public class Transport(
    private val client: OkHttpClient,
    private val trust: TransportTrust,
    private val localNetwork: LocalNetworkAccess,
    private val network: DeviceNetwork,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val systemClient by lazy { clientFor(includesUserStore = false) }
    private val networkState get() = network.link.value.state
    private val userClient by lazy { clientFor(includesUserStore = true) }

    /**
     * Runs on the [dispatcher] because the body still arrives when the call returns.
     * A write that left the phone and has no answer ends with [StackError.AnswerLost].
     */
    internal suspend fun call(
        profile: Profile,
        request: Request,
        isWrite: Boolean = false,
    ): Outcome<Answer> =
        if (isWrite && networkState == NetworkState.NONE) {
            Outcome.Failure(StackError.NoNetwork(NetworkState.NONE))
        } else {
            send(profile, request, isWrite)
        }

    private suspend fun send(
        profile: Profile,
        request: Request,
        isWrite: Boolean,
    ): Outcome<Answer> =
        withContext(dispatcher) {
            val connected = if (profile.areUserCertificatesTrusted) userClient else systemClient
            val call = connected.newCall(request)
            val sent = SentRequest().also(call::addEventListener)
            try {
                call.executeAsync().use { response ->
                    val body = response.body.readLimited()
                    when {
                        isWrite && (body == null || response.code in LOST_BY_A_PROXY) -> {
                            Outcome.Failure(StackError.AnswerLost)
                        }

                        body == null -> {
                            Outcome.Failure(StackError.AnswerTooLarge)
                        }

                        else -> {
                            Outcome.Success(Answer(request.url, response.code, body))
                        }
                    }
                }
            } catch (exception: IOException) {
                val isLost = isWrite && sent.isPossible
                Outcome.Failure(if (isLost) StackError.AnswerLost else errorOf(exception, request.url.host))
            }
        }

    internal suspend fun <T> read(
        profile: Profile,
        request: Request,
        format: DeserializationStrategy<T>,
    ): Outcome<T> =
        call(profile, request).then { answer -> if (answer.isSuccess) answer.parse(format) else answer.toFailure() }

    private fun clientFor(includesUserStore: Boolean): OkHttpClient {
        val trustManager = trust.trustManager(includesUserStore)
        val context = SSLContext.getInstance("TLS")
        context.init(null, arrayOf(trustManager), null)
        return client
            .newBuilder()
            .sslSocketFactory(context.socketFactory, trustManager)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .build()
    }

    private suspend fun errorOf(
        exception: IOException,
        host: String,
    ): StackError =
        when {
            networkState == NetworkState.SIGN_IN_PAGE -> StackError.NoNetwork(NetworkState.SIGN_IN_PAGE)
            exception.isAboutCertificate() -> StackError.UntrustedCertificate
            networkState != NetworkState.CONNECTED -> StackError.NoNetwork(networkState)
            localNetwork.isBlocked(host) -> StackError.LocalNetworkBlocked
            else -> StackError.Unreachable
        }

    private fun IOException.isAboutCertificate(): Boolean =
        withCausesAndOtherAttempts().any { it is CertificateException || it is SSLPeerUnverifiedException }

    private fun Throwable.withCausesAndOtherAttempts(): Set<Throwable> {
        val seen = mutableSetOf<Throwable>()
        val open = ArrayDeque(listOf(this))
        while (open.isNotEmpty()) {
            val next = open.removeFirst()
            if (seen.add(next)) open += listOfNotNull(next.cause) + next.suppressed
        }
        return seen
    }

    /**
     * Records if a server can have the request. A connection that closes can refuse the headers, and OkHttp then sends
     * the request on another one. The start of the headers thus proves nothing. OkHttp calls this from its own threads.
     */
    private class SentRequest : EventListener() {
        @Volatile
        var isPossible = false
            private set

        override fun requestHeadersEnd(
            call: Call,
            request: Request,
        ) {
            isPossible = true
        }
    }

    // An answer can have no header with its size, or a larger size after gzip, so the read has the limit too.
    private fun ResponseBody.readLimited(): String? {
        if (contentLength() > LARGEST_ANSWER) return null
        val charset = contentType()?.charset() ?: Charsets.UTF_8
        return source().use { if (it.request(LARGEST_ANSWER + 1)) null else it.readString(charset) }
    }

    private companion object {
        /** The parser needs some times this size, and Android gives an app 256 MB on many phones. */
        const val LARGEST_ANSWER = 16L * 1024 * 1024

        /** A proxy also answers this if its connection to the server ended after the request. */
        val LOST_BY_A_PROXY = setOf(HttpURLConnection.HTTP_BAD_GATEWAY, HttpURLConnection.HTTP_GATEWAY_TIMEOUT)
    }
}
