package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.transformWhile
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import java.time.Instant

/** The live tails of a [FakeLogSource]. */
class FakeTails {
    private val open = mutableListOf<Channel<LogTail>>()

    /** The start of each tail that was asked for. */
    val starts = mutableListOf<Instant>()

    /** Loki gives some of the lines that it already has, and promises nothing about them. */
    var hasPast = true

    /** Why no tail opens. */
    var refusal: TailEnd? = null
    val openCount: Int
        get() = open.size

    fun send(part: LogTail) {
        open.forEach { it.trySend(part) }
    }

    fun end(reason: TailEnd) {
        send(LogTail.Ended(reason))
    }

    internal fun open(
        since: Instant,
        past: () -> LogTail.Lines,
    ): Flow<LogTail> =
        flow {
            starts += since
            val parts = Channel<LogTail>(Channel.UNLIMITED)
            parts.trySend(refusal?.let { LogTail.Ended(it) } ?: LogTail.Open)
            if (hasPast) parts.trySend(past())
            open += parts
            try {
                emitAll(parts.receiveAsFlow())
            } finally {
                open -= parts
            }
        }.transformWhile { part ->
            emit(part)
            part !is LogTail.Ended
        }
}
