package org.dr460nf1r3.dragoneye.core.auth.http

import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.IOException

// A message of Loki has up to 100 lines, so more of them would need too much memory.
private const val WAITING_FRAMES = 2
private const val HTTP_SWITCHING_PROTOCOLS = 101

/** The last frame is not an [Frame.Event]. The end of the collection closes the connection, also while it opens. */
internal fun socketFrames(
    request: Request,
    client: () -> OkHttpClient,
): Flow<Frame> =
    callbackFlow {
        val socket = client().newWebSocket(request, FrameListener(channel))
        awaitClose { socket.cancel() }
    }.buffer(WAITING_FRAMES)

/** Stops the thread that reads the connection until a frame has a place. TCP then slows the server. */
private class FrameListener(
    private val frames: SendChannel<Frame>,
) : WebSocketListener() {
    override fun onOpen(
        webSocket: WebSocket,
        response: Response,
    ) {
        frames.trySendBlocking(Frame.Event(StreamEvent.Open))
    }

    override fun onMessage(
        webSocket: WebSocket,
        text: String,
    ) {
        if (text.length > ByteLimit.MESSAGE.bytes) {
            end(Frame.End(Outcome.Failure(StackError.AnswerTooLarge)))
        } else {
            frames.trySendBlocking(Frame.Event(StreamEvent.Message(text)))
        }
    }

    override fun onClosing(
        webSocket: WebSocket,
        code: Int,
        reason: String,
    ) {
        end(Frame.End(Outcome.Success(SocketEnd.Closed(code, reason))))
    }

    override fun onFailure(
        webSocket: WebSocket,
        t: Throwable,
        response: Response?,
    ) {
        val refusal = response?.takeIf { it.code != HTTP_SWITCHING_PROTOCOLS }
        end(refusal?.let(::endOf) ?: Frame.Broken(t as? IOException ?: IOException(t)))
    }

    private fun endOf(refusal: Response): Frame =
        try {
            val body = refusal.body.textWithin(ByteLimit.ANSWER)
            val answer = body?.let { SocketEnd.Refused(Answer(refusal.request.url, refusal.code, it)) }
            Frame.End(answer?.let { Outcome.Success(it) } ?: Outcome.Failure(StackError.AnswerTooLarge))
        } catch (exception: IOException) {
            Frame.Broken(exception)
        }

    private fun end(frame: Frame) {
        frames.trySendBlocking(frame)
        frames.close()
    }
}
