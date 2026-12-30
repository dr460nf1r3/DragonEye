package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toKotlinDuration

private val TICK = 1.seconds

/** Keeps the tail of one run open. After each new connection, a query brings the lines that the tail did not send. */
internal class LiveTail(
    private val connect: (since: Instant) -> Flow<LogTail>,
    private val gaps: GapQuery,
    private val network: DeviceNetwork,
    private val clock: Clock,
    private val lines: LiveLines,
    private val state: MutableStateFlow<LiveState>,
) {
    private var completeUntil = lines.newest
    private var isComplete = true
    private var openedAt: Instant? = null

    /** Returns when the tail ends without the user. The connection is open only while [activity] is true. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun run(activity: Flow<Boolean>): TailEnd =
        coroutineScope {
            val helpers = listOf(launch { lines.show() }, launch { count() })
            val end = activity.mapLatest { if (it) keepOpen() else pause() }.first()
            helpers.forEach { it.cancel() }
            end
        }

    private suspend fun pause(): Nothing {
        changeTo(Phase.CONNECTING)
        awaitCancellation()
    }

    private suspend fun count(): Nothing {
        while (true) {
            delay(TICK)
            openedAt?.let { opened -> state.update { it.copy(rate = lines.rate(opened)) } }
        }
    }

    private suspend fun keepOpen(): TailEnd {
        val attempts = Attempts(clock)
        while (true) {
            val end = endsOfConnection(attempts).first()
            val pause = attempts.waitAfter(end) ?: return end
            if (pause > Duration.ZERO) waitFor(pause, end)
        }
    }

    // A network that comes makes the pause shorter.
    private suspend fun waitFor(
        pause: Duration,
        end: TailEnd,
    ) {
        val isOffline = (end as? TailEnd.Failed)?.error is StackError.NoNetwork
        changeTo(if (isOffline) Phase.NO_NETWORK else Phase.CONNECTING)
        val links = if (isOffline) network.link else network.link.drop(1)
        withTimeoutOrNull(pause.toKotlinDuration()) { links.first { it.state == NetworkState.CONNECTED } }
        changeTo(Phase.CONNECTING)
    }

    private fun changeTo(phase: Phase) {
        openedAt = null
        state.update { it.copy(phase = phase, rate = null) }
    }

    // The collector takes only the first end, which closes the connection.
    private fun endsOfConnection(attempts: Attempts): Flow<TailEnd> =
        channelFlow {
            if (isComplete) completeUntil = lines.newest.coerceAtMost(clock.instant())
            isComplete = false
            launch { send(awaitOtherNetwork()) }
            connect(completeUntil).collect { part ->
                when (part) {
                    LogTail.Open -> {
                        attempts.opened()
                        openedAt = openedAt ?: clock.instant()
                        state.update { it.copy(phase = Phase.OPEN) }
                        launch { fillGap()?.let { send(it) } }
                    }

                    is LogTail.Lines -> {
                        lines.add(part)
                    }

                    is LogTail.Ended -> {
                        send(part.reason)
                    }
                }
            }
        }

    // The connection stays on the network before, which can be gone or cost money.
    private suspend fun awaitOtherNetwork(): TailEnd {
        val id = network.link.value.id
        val next = network.link.first { it.id != id }
        val isGone = next.state == NetworkState.NONE
        return TailEnd.Failed(if (isGone) StackError.NoNetwork(next.state) else StackError.Unreachable)
    }

    private suspend fun fillGap(): TailEnd? =
        when (val gap = gaps.linesSince(completeUntil)) {
            is Outcome.Success -> {
                lines.add(gap.value)
                isComplete = true
                null
            }

            is Outcome.Failure -> {
                TailEnd.Failed(gap.error)
            }
        }
}
