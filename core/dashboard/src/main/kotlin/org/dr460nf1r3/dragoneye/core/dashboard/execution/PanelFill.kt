package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isEndOfEarlierValue
import javax.inject.Inject
import kotlin.time.Duration

private const val QUERIES_AT_ONCE = 2
private const val LARGEST_FILL = 100

// About the width of the screen of a phone.
private const val DEFAULT_WIDTH = 1_000

/** Queries the panels of a dashboard that are not on the screen, so the phone keeps all of them. */
internal class PanelFill
    @Inject
    constructor(
        private val reader: PanelStates,
        private val results: PanelResults,
        private val periods: DashboardPeriods,
        private val requests: PanelRequests,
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
            onResult: suspend (DashboardView) -> Unit = {},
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
            return view.askedPanels(period, requests).filter {
                it.key !in view.widths && !view.resolved.isWaiting(it) && session.needsFill(it.key, pause, period.now)
            }
        }

        private suspend fun fill(
            view: DashboardView,
            panel: Panel,
            onResult: suspend (DashboardView) -> Unit,
        ): StackError? {
            val period = periods.periodOf(view.resolved.dashboard)
            val state = reader.read(panel, view, period)
            results.noteFill(view, panel.key)
            if (state.isNewToStore) onResult(view)
            return (state as? PanelState.Failed)?.error
        }
    }

/** The visible panels and the first hidden ones, without the ones whose answer the phone must not keep. */
internal fun DashboardView.askedPanels(
    period: QueryPeriod,
    requests: PanelRequests,
): List<Panel> =
    resolved.rows
        .asSequence()
        .flatMap { it.panels }
        .filter { it.isKeepable && !requests.canBeConfidential(this, it, period) }
        .filterIndexed { index, panel -> index < LARGEST_FILL || panel.key in widths }
        .toList()

/** True for a new answer, and for an error that ends the answer before. */
internal val PanelState.isNewToStore: Boolean
    get() =
        when (this) {
            PanelState.Loading -> false
            is PanelState.Ready -> true
            is PanelState.Failed -> error.isEndOfEarlierValue
        }
