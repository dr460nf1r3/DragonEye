package org.dr460nf1r3.dragoneye.feature.notifications.profile

import org.dr460nf1r3.dragoneye.core.model.StackError

/** The names in the configuration of Alertmanager. */
internal sealed interface Receivers {
    data object Loading : Receivers

    data class Loaded(
        val names: List<String>,
    ) : Receivers

    data class Failed(
        val error: StackError,
    ) : Receivers
}
