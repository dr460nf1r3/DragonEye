package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

@Immutable
internal sealed interface SilenceListState {
    data object Loading : SilenceListState

    data object NoProfile : SilenceListState

    data object NoAlertmanager : SilenceListState

    data class Failed(
        val error: StackError,
    ) : SilenceListState

    data class Content(
        val sections: List<SilenceSection>,
        val isRefreshing: Boolean = false,
        /** Why the last refresh did not work. */
        val problem: StackError? = null,
        val notice: SilenceNotice? = null,
        val question: ExtensionQuestion? = null,
    ) : SilenceListState
}
