package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Duration
import javax.inject.Inject

private const val QUERIES_AT_ONCE = 2
private const val LARGEST_FILL = 100

// About the width of the screen of a phone.
private const val DEFAULT_WIDTH = 1_000

/** Queries the panels of a dashboard that are not on the screen, so the phone keeps all of them. */
internal class PanelFill
    @Inject
    constructor(
        private val answers: PanelAnswers,
        private val results: PanelResults,
        private val periods: DashboardPeriods,
    ) {
        /**
         * Asks for each hidden panel whose last attempt is older than the [pause]. It starts each query after
         * [awaitTurn], and none after an error for which [isEnd] is true. Gives this error.
         */
        suspend fun run(
            view: DashboardView,
            pause: Duration,
            isEnd: (StackError) -> Boolean,
            awaitTurn: suspend () -> Unit = {},
            onResult: (DashboardView) -> Unit = {},
        ): StackError? {
            val panels = missingPanels(view, pause)
            val width = view.widths.values.maxOrNull() ?: DEFAULT_WIDTH
            val all = view.copy(widths = view.widths + panels.associate { it.key to width })
            val end = MutableStateFlow<StackError?>(null)
            val waiting = Channel<Panel>(panels.size.coerceAtLeast(1))
            panels.forEach { waiting.trySend(it) }
            waiting.close()
            coroutineScope {
                repeat(QUERIES_AT_ONCE) {
                    launch {
                        for (panel in waiting) {
                            awaitTurn()
                            if (end.value == null) fill(all, panel, onResult)?.takeIf(isEnd)?.let { end.value = it }
                        }
                    }
                }
            }
            return end.value
        }

        private fun missingPanels(
            view: DashboardView,
            pause: Duration,
        ): List<Panel> {
            val session = results.session(view) ?: return emptyList()
            val period = periods.periodOf(view.resolved.dashboard)
            return view.resolved.rows
                .asSequence()
                .flatMap { it.panels }
                .filter { it.sentTargets.isNotEmpty() && !it.canHaveLogLines(view.targetsOf(it, period)) }
                .take(LARGEST_FILL)
                .filter { it.key !in view.widths && session.needsFill(it.key, period.now - pause) }
                .toList()
        }

        private suspend fun fill(
            view: DashboardView,
            panel: Panel,
            onResult: (DashboardView) -> Unit,
        ): StackError? {
            val period = periods.periodOf(view.resolved.dashboard)
            val state = answers.answer(view, panel, period)
            results.noteFill(view, panel.key, period.now)
            if (state is PanelState.Ready) onResult(view)
            return (state as? PanelState.Failed)?.error
        }
    }
