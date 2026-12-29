package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline

@Immutable
data class BackgroundRefresh(
    /** False if the phone keeps no data for offline use, so there is nothing to refresh. */
    val isPossible: Boolean,
    val choices: ProfileOffline,
)
