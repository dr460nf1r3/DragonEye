package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.time.Clock

/**
 * Sends a data message through the HTTP v1 API of FCM. Google can end an access token early, so a message gets one more
 * try with a new token after a 401.
 */
internal class FcmSender(
    account: FcmServiceAccount,
    clock: Clock,
    logger: Logger,
    address: URI = URI("https://fcm.googleapis.com"),
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PushSender {
    override val way: PushWay = PushWay.FCM

    private val target = address.resolve("/v1/projects/${account.projectId}/messages:send")
    private val client = GoogleClient(dispatcher)
    private val login = FcmLogin(account = account, client = client, clock = clock, logger = logger)

    override suspend fun send(
        endpoint: PushEndpoint,
        message: PushMessage,
    ): PushResult =
        if (endpoint is PushEndpoint.Fcm) {
            try {
                sendWithLogin(FcmRequest.sending(message, endpoint).toJson())
            } catch (_: IOException) {
                PushResult.Later(after = null)
            }
        } else {
            PushResult.Refused(status = null)
        }

    private suspend fun sendWithLogin(body: String): PushResult {
        val access = login.access()
        val result = post(body, access)
        return if (access is FcmLogin.Answer.Access && result == UNAUTHORIZED) {
            post(body, login.access(refused = access))
        } else {
            result
        }
    }

    private suspend fun post(
        body: String,
        login: FcmLogin.Answer,
    ): PushResult =
        when (login) {
            is FcmLogin.Answer.Failure -> {
                login.result
            }

            is FcmLogin.Answer.Access -> {
                val headers =
                    mapOf("Authorization" to "Bearer ${login.value}", "Content-Type" to "application/json")
                client.post(address = target, body = body, headers = headers).toFcmResult()
            }
        }

    private companion object {
        val UNAUTHORIZED = PushResult.Refused(HttpURLConnection.HTTP_UNAUTHORIZED)
    }
}
