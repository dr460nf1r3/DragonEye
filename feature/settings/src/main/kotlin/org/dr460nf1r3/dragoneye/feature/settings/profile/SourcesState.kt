package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The data sources that the user can choose from. */
@Immutable
sealed interface SourcesState {
    /** The app can only ask Grafana after the login. */
    data object SignedOut : SourcesState

    data object Loading : SourcesState

    data class Loaded(
        val prometheus: List<DataSource>,
        val alertmanager: List<DataSource>,
        val loki: List<DataSource>,
    ) : SourcesState

    data class Failed(
        val error: StackError,
    ) : SourcesState
}
