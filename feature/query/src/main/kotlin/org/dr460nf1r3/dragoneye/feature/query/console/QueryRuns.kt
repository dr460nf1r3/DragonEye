package org.dr460nf1r3.dragoneye.feature.query.console

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.queryview.QueryPeriods
import javax.inject.Inject

/** Runs one query at a time. */
internal class QueryRuns
    @Inject
    constructor(
        private val console: Console,
        private val periods: QueryPeriods,
    ) {
        private val current = MutableStateFlow(ConsoleResult())
        private val width = MutableStateFlow(0)
        private var running: Job? = null
        val result: StateFlow<ConsoleResult> = current.asStateFlow()

        /** The number of samples depends on the [width] of the result, so the first run waits for it. */
        fun measure(width: Int) {
            this.width.value = width
        }

        /** The period that the [query] has if it runs now. */
        fun periodOf(query: ConsoleQuery): TimeRange = periods.rangeOf(query.window)

        fun start(
            scope: CoroutineScope,
            profile: Profile,
            query: ConsoleQuery,
        ) {
            running?.cancel()
            current.update { it.copy(isRunning = true, problem = null) }
            running =
                scope.launch {
                    val panel = console.panel(profile, query)
                    console.run(profile, query, width.first { it > 0 }).collect { state ->
                        current.update { it.after(state, query, panel) }
                    }
                }
        }

        fun stop() {
            running?.cancel()
            current.update { it.copy(isRunning = false) }
        }

        fun forget() {
            running?.cancel()
            current.value = ConsoleResult()
        }
    }

internal fun ConsoleResult.after(
    state: PanelState,
    query: ConsoleQuery,
    panel: Panel,
): ConsoleResult =
    when (state) {
        PanelState.Loading -> copy(isRunning = true, problem = null)
        is PanelState.Failed -> ConsoleResult(answer.takeUnless { state.error.isRefusal }, problem = state.error)
        is PanelState.Ready -> ConsoleResult(answer(state, query, panel))
    }

private fun answer(
    state: PanelState.Ready,
    query: ConsoleQuery,
    panel: Panel,
): ConsoleResult.Answer {
    val data = if (query.mode == ConsoleQuery.Mode.TABLE) state.data.withValuesFirst() else state.data
    return ConsoleResult.Answer(
        query = query,
        panel = panel,
        data = data,
        range = state.range,
        readAt = state.readAt,
    )
}

// Prometheus gives the time first and the value last, but a phone only shows the first columns without a scroll.
private fun PanelData.withValuesFirst(): PanelData =
    copy(
        frames =
            frames.map { frame ->
                val (values, others) = frame.fields.partition { it.column is Column.Numbers }
                val (times, labels) = others.partition { it.column is Column.Times }
                frame.copy(fields = values + labels + times)
            },
    )
