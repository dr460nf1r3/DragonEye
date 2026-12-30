package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import kotlin.time.Duration.Companion.seconds

// A rotation or a short look at another app is no reason to connect again.
private val PAUSE_AFTER = 5.seconds

/** Runs a query and then adds its new lines to the list of [runs] until the [stop]. Call it from one thread. */
public class LiveRuns(
    private val source: LogSource,
    private val runs: LogRuns,
    private val network: DeviceNetwork,
    private val clock: Clock,
    private val threads: CoroutineDispatcher = Dispatchers.Default,
) {
    private val current = MutableStateFlow(LiveState())
    private val follow = MutableStateFlow(true)
    private val visibility = MutableStateFlow(true)
    private var scope: CoroutineScope? = null
    private var tailing: Job? = null
    private var lines: LiveLines? = null

    public val state: StateFlow<LiveState> = current.asStateFlow()

    /** Without lines from the query there is no tail, and [LogRuns.result] has the reason. */
    public fun start(
        scope: CoroutineScope,
        profile: Profile,
        query: suspend () -> LogQuery,
    ) {
        end()
        this.scope = scope
        current.value = LiveState(LiveState.Phase.CONNECTING)
        val page = runs.start(scope, profile, query)
        tailing =
            scope.launch {
                page.join()
                val result = runs.result.value
                val answer = result.answer.takeIf { result.problem == null }
                current.value = if (answer == null) LiveState() else tail(profile, answer)
            }
    }

    /** Ends the query and the tail. The list keeps its lines and gets those that wait. */
    public fun stop() {
        val left = lines
        end()
        runs.stop()
        if (left != null) scope?.launch { left.release() }
    }

    /** Also removes the lines. */
    public fun forget() {
        end()
        runs.forget()
    }

    /** New lines wait while the user reads another place than the newest line. */
    public fun follow(isAtNewest: Boolean) {
        follow.value = isAtNewest
        val lines = lines ?: return
        if (isAtNewest) scope?.launch { lines.release() }
    }

    /** A tail that nobody sees closes its connection after some seconds, and later brings the lines that it missed. */
    public fun show(isVisible: Boolean) {
        visibility.value = isVisible
    }

    private fun end() {
        tailing?.cancel()
        lines = null
        current.value = LiveState()
    }

    private suspend fun tail(
        profile: Profile,
        answer: LogResult.Answer,
    ): LiveState {
        val lines =
            LiveLines(
                runs = runs,
                answer = answer,
                clock = clock,
                threads = threads,
                follow = follow,
                onWaiting = { count -> current.update { it.copy(waiting = count) } },
            )
        this.lines = lines
        val query = answer.query
        val tail =
            LiveTail(
                connect = { since ->
                    source.tail(
                        profile = profile,
                        source = query.source,
                        expression = query.expression,
                        since = since,
                    )
                },
                gaps =
                    GapQuery(source = source, profile = profile, query = query, clock = clock, threads = threads),
                network = network,
                clock = clock,
                lines = lines,
                state = current,
            )
        val end = tail.run(activity())
        lines.release()
        this.lines = null
        return LiveState(end = end)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun activity(): Flow<Boolean> {
        val delayed =
            visibility.transformLatest { isVisible ->
                if (!isVisible) delay(PAUSE_AFTER)
                emit(isVisible)
            }
        return delayed.distinctUntilChanged()
    }
}
