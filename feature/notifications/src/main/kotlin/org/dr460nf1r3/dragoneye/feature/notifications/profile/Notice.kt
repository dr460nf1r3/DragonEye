package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** The state of the notifications of a profile in words. */
@Immutable
internal data class Notice(
    val severity: Severity,
    val title: String,
    val text: String,
)
