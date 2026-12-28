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
    private var running: Job? = null
    private var profile: Profile? = null
    private var count = 0
    public val result: StateFlow<LogResult> = current.asStateFlow()

    /** Asks for the [query] after the last run ended, so it can read what the user set in another screen. */
    public fun start(
        scope: CoroutineScope,
        profile: Profile,
        query: suspend () -> LogQuery,
    ) {
        running?.cancel()
        this.profile = profile
        count++
        current.update { LogResult(answer = it.answer, isRunning = true) }
        val number = count
        running =
            scope.launch {
                val asked = query()
                load(profile = profile, paging = LogPaging(asked), query = asked, number = number)
            }
    }

    /** Continues the list, unless it has all lines or a request runs. */
    public fun loadOlder(scope: CoroutineScope) {
        val profile = profile ?: return
        val answer = current.value.answer?.takeIf { it.hasOlder && running?.isActive != true } ?: return
        current.update { it.copy(isLoadingOlder = true, olderProblem = null) }
        running =
            scope.launch {
                load(profile = profile, paging = answer.paging, query = answer.query, number = answer.number)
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
        paging: LogPaging,
        query: LogQuery,
        number: Int,
    ) {
        val next = paging.next ?: return
        source.lines(profile, next).collect { page ->
            when (page) {
                is Outcome.Success -> {
                    val answer = paging.continued(page.value, query, number)
                    current.update { it.copy(answer = answer, isRunning = false, isLoadingOlder = false) }
                }

                is Outcome.Failure -> {
                    current.update { it.failed(page) }
                }
            }
        }
    }

    private suspend fun LogPaging.continued(
        page: LogPage,
        query: LogQuery,
        number: Int,
    ): LogResult.Answer =
        withContext(threads) {
            val all = with(page)
            LogResult.Answer(query = query, paging = all, lines = all.lines.withKeys(), number = number)
        }
}

private fun LogResult.failed(page: Outcome.Failure): LogResult =
    if (isLoadingOlder) {
        copy(isLoadingOlder = false, olderProblem = page.error)
    } else {
        copy(isRunning = false, problem = page.error)
    }
