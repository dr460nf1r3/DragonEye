package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

/** The alerts of one profile in the list. */
@Immutable
internal data class AlertPart(
    val profile: Profile,
    val state: AlertFeed.State,
    val groups: List<AlertGroup> = emptyList(),
)
