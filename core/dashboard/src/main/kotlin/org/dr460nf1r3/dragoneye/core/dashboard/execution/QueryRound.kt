package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import java.util.concurrent.ConcurrentHashMap

/** The answers of one refresh. Panels that share the result of another panel need its work only one time. */
internal class QueryRound {
    private val answers = ConcurrentHashMap<PanelRequest, Answer<PanelData>>()
    private val shared = ConcurrentHashMap<Any, Answer<RawResult>>()

    suspend fun answerTo(
        request: PanelRequest,
        query: suspend (PanelRequest) -> Outcome<PanelData>,
    ): Outcome<PanelData> = answers.computeIfAbsent(request) { Answer() }.orElse { query(request) }

    /** No panel can wait for itself here, because a panel with a circle never asks for its sources. */
    suspend fun resultOf(
        source: PanelKey,
        hasTransformations: Boolean,
        period: QueryPeriod,
        result: suspend () -> Outcome<RawResult>,
    ): Outcome<RawResult> =
        shared.computeIfAbsent(Triple(source, hasTransformations, period)) { Answer() }.orElse(result)

    private class Answer<T> {
        private val mutex = Mutex()
        private var value: Outcome<T>? = null

        suspend fun orElse(work: suspend () -> Outcome<T>): Outcome<T> =
            mutex.withLock { value ?: work().also { value = it } }
    }
}
