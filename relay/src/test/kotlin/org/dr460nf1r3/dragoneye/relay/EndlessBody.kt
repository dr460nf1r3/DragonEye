package org.dr460nf1r3.dragoneye.relay

import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import kotlin.time.Duration.Companion.seconds

/** Sends a body without an end. The relay can only answer if it does not read it. */
internal suspend fun assertRefusedUnread(
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    send: suspend (ByteReadChannel) -> HttpResponse,
) {
    val endless = ByteChannel()
    val answer = withContext(dispatcher) { withTimeout(10.seconds) { send(endless) } }
    assertEquals(HttpStatusCode.Unauthorized, answer.status)
    endless.cancel(cause = null)
}
