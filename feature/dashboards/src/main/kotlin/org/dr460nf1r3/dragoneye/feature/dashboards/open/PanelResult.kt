package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRefusal

/**
 * What a panel shows. An [answer] together with an [error] is stale: the last refresh failed, and the answer is the one
 * before it. After a refusal there is no such answer, because the user must not see it or can be another one.
 */
@Immutable
internal data class PanelResult(
    val answer: PanelState.Ready? = null,
    val error: StackError? = null,
    val isLoading: Boolean = false,
)

/** The viewer can repeat the answer before a failed refresh, which does not make it a new one. */
internal fun PanelResult.after(state: PanelState): PanelResult =
    when (state) {
        PanelState.Loading -> copy(isLoading = true)
        is PanelState.Ready -> after(state.copy(isDue = false)).copy(isLoading = state.isDue)
        is PanelState.Failed -> PanelResult(answer = answer.takeUnless { state.error.isRefusal }, error = state.error)
    }

private fun PanelResult.after(answer: PanelState.Ready) = if (answer == this.answer) this else PanelResult(answer)
