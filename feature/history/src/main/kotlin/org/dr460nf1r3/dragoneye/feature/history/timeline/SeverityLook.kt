package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.history.R

/** The mark of a severity and the word for it. */
internal enum class SeverityLook(
    val mark: Severity,
    @get:StringRes val label: Int,
) {
    CRITICAL(Severity.CRITICAL, R.string.history_critical),
    WARNING(Severity.WARNING, R.string.history_warning),
    INFO(Severity.INFO, R.string.history_info),
    OTHER(Severity.NEUTRAL, R.string.history_other),
}
