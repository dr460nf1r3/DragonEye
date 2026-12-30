package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.line.withKeys
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Runs one query at a time and loads its older lines. Call it from one thread. */
public class LogRuns(
    private val source: LogSource,
    /** For the work with all lines of a list, which is too much for the thread that draws. */
    private val threads: CoroutineDispatcher = Dispatchers.Default,
) {
    private val current = MutableStateFlow(LogResult())
    private val turn = Mutex()
    private var running: Job? = null
    private var profile: Profile? = null
    private var count = 0
    public val result: StateFlow<LogResult> = current.asStateFlow()

    /** Asks for the [query] after the last run ended, so it can read what the user set in another screen. */
    public fun start(
        scope: CoroutineScope,
        profile: Profile,
        query: suspend () -> LogQuery,
    ): Job {
        running?.cancel()
        this.profile = profile
        count++
        current.update { LogResult(answer = it.answer, isRunning = true) }
        val number = count
        val run =
            scope.launch {
                val asked = query()
                load(profile, asked) { page ->
                    turn.withLock {
                        show(before = LogPaging(asked), query = asked, number = number) { it.with(page) }
                    }
                }
            }
        running = run
        return run
    }

    /** Continues the list, unless it has all lines or a request runs. */
    public fun loadOlder(scope: CoroutineScope) {
        val profile = profile ?: return
        val answer = current.value.answer?.takeIf { running?.isActive != true }
        val next = answer?.run { paging.next } ?: return
        current.update { it.copy(isLoadingOlder = true, olderProblem = null) }
        running =
            scope.launch {
                load(profile, next) { page ->
                    amend(answer.number) { paging ->
                        if (paging.next?.range == next.range) paging.with(page) else paging
                    }
                }
            }
    }

    /**
     * Changes the list of the run with this [number], if it is still the visible one. A live tail and an older page can
     * come at the same time.
     */
    internal suspend fun amend(
        number: Int,
        change: (LogPaging) -> LogPaging,
    ) {
        turn.withLock {
            val answer = current.value.answer?.takeIf { it.number == number } ?: return
            show(before = answer.paging, query = answer.query, number = number, change = change)
        }
    }

    public fun stop() {
        running?.cancel()
        current.update { it.copy(isRunning = false, isLoadingOlder = false) }
    }

    public fun forget() {
        running?.cancel()
        current.value = LogResult()
    }

    private suspend fun load(
        profile: Profile,
        query: LogQuery,
        onPage: suspend (LogPage) -> Unit,
    ) {
        source.lines(profile, query).collect { page ->
            when (page) {
                is Outcome.Success -> {
                    onPage(page.value)
                    current.update { it.copy(isRunning = false, isLoadingOlder = false) }
                }

                is Outcome.Failure -> {
                    current.update { it.failed(page) }
                }
            }
        }
    }

    private suspend fun show(
        before: LogPaging,
        query: LogQuery,
        number: Int,
        change: (LogPaging) -> LogPaging,
    ) {
        val answer =
            withContext(threads) {
                val paging = change(before)
                LogResult.Answer(query = query, paging = paging, lines = paging.lines.withKeys(), number = number)
            }
        current.update { it.copy(answer = answer) }
    }
}

private fun LogResult.failed(page: Outcome.Failure): LogResult =
    if (isLoadingOlder) {
        copy(isLoadingOlder = false, olderProblem = page.error)
    } else {
        copy(isRunning = false, problem = page.error)
    }
