package org.dr460nf1r3.dragoneye.feature.query.target

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.query.R

internal val Health.mark: Severity
    get() =
        when (this) {
            Health.UP -> Severity.OK
            Health.DOWN -> Severity.CRITICAL
            Health.UNKNOWN -> Severity.NEUTRAL
        }

@get:StringRes
internal val Health.label: Int
    get() =
        when (this) {
            Health.UP -> R.string.targets_up
            Health.DOWN -> R.string.targets_down
            Health.UNKNOWN -> R.string.targets_unknown
        }
