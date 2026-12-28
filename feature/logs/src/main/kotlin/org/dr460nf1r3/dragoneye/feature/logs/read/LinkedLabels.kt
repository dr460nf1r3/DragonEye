package org.dr460nf1r3.dragoneye.feature.logs.read

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelSearch
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDrafts
import org.dr460nf1r3.dragoneye.feature.logs.editor.replaced
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsState

/** Makes the first query of the [drafts] from the labels of a [link], as soon as Loki says which of them it has. */
internal class LinkedLabels(
    private val link: RelatedSearch?,
    private val drafts: LogDrafts,
    private val labels: LabelSearch,
) {
    private val current = MutableStateFlow<LogsState?>(LogsState.Loading.takeUnless { link == null || drafts.isKept })
    private var asking: Job? = null

    /** Null if the screen shows the editor. */
    val state: StateFlow<LogsState?> = current.asStateFlow()

    /** Calls [onQuery] after it wrote a query. It does nothing if the link has one already. */
    fun solve(
        scope: CoroutineScope,
        place: LabelSearch.Place,
        onQuery: () -> Unit,
    ) {
        asking?.cancel()
        if (link == null || current.value == null) return
        current.value = LogsState.Loading
        asking =
            scope.launch {
                when (val answer = labels.selectorFor(place, link.matchers)) {
                    is Outcome.Failure -> {
                        current.value = LogsState.Failed(answer.error)
                    }

                    is Outcome.Success -> {
                        val selector = answer.value
                        if (selector == null) {
                            current.value = LogsState.NoLabels(link.matchers.map { it.name }.distinct())
                        } else {
                            drafts.write(drafts.current.replaced(selector))
                            current.value = null
                            onQuery()
                        }
                    }
                }
            }
    }

    /** Shows the empty editor, also after the end of the process. */
    fun skip() {
        drafts.write(drafts.current)
        current.value = null
    }
}
