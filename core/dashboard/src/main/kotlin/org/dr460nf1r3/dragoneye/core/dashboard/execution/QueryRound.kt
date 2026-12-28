package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import java.util.concurrent.ConcurrentHashMap

/** The answers of one refresh. Panels that share the result of another panel need its queries only one time. */
internal class QueryRound {
    private val answers = ConcurrentHashMap<PanelRequest, Answer>()

    suspend fun answerTo(
        request: PanelRequest,
        query: suspend (PanelRequest) -> Outcome<PanelData>,
    ): Outcome<PanelData> = answers.computeIfAbsent(request) { Answer() }.orElse { query(request) }

    private class Answer {
        private val mutex = Mutex()
        private var value: Outcome<PanelData>? = null

        suspend fun orElse(query: suspend () -> Outcome<PanelData>): Outcome<PanelData> =
            mutex.withLock { value ?: query().also { value = it } }
    }
}
