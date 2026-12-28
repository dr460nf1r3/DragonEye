package org.dr460nf1r3.dragoneye.feature.health.report

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.feature.health.R

/** What the app reads with one request. */
internal enum class Part(
    @StringRes val label: Int,
) {
    STATUS(R.string.health_status),
    VERSION(R.string.health_version),
    RUNTIME(R.string.health_runtime),
    STORAGE(R.string.health_storage),
    TARGETS(R.string.health_targets),
    RULES(R.string.health_rules),
    CONFIGURATION(R.string.health_configuration),
    NOTIFICATIONS(R.string.health_notifications),
}
