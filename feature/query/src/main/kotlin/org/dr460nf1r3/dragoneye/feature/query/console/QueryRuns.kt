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
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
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
            current.update { it.copy(isRunning = true, problem = null, refused = null) }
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

        /** The [query] gives log lines, so it does not run. */
        fun refuse(query: ConsoleQuery) {
            stop()
            current.update { it.copy(refused = query) }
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
    val shown = if (query.language == QueryLanguage.LOGQL) state.data.withVisibleTexts() else state.data
    val data = if (query.mode == ConsoleQuery.Mode.TABLE) shown.withValuesFirst() else shown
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

// A label from a parser is a part of a log line, so it can have signs that nobody sees or that turn the text.
private fun PanelData.withVisibleTexts(): PanelData =
    copy(frames = frames.map { frame -> frame.copy(fields = frame.fields.map { it.withVisibleTexts() }) })

private fun Field.withVisibleTexts(): Field {
    val texts = column as? Column.Texts
    return copy(
        name = visible(name),
        displayName = displayName?.let(::visible),
        column = if (texts == null) column else Column.Texts(texts.values.map { it?.let(::visible) }),
    )
}

// A series without the label has an empty cell.
private fun visible(text: String) = if (text.isEmpty()) text else visibleName(text)
