package org.dr460nf1r3.dragoneye.feature.notifications.component

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

@Immutable
internal data class Notice(
    val severity: Severity,
    val title: String,
    val text: String,
)
