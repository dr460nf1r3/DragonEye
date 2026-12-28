package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.delay
import kotlin.time.Duration

/** False if there is no refresh interval, so the caller stops. */
internal suspend fun waitFor(refresh: Duration?): Boolean {
    val interval = refresh?.takeIf { it.isPositive() }
    interval?.let { delay(it) }
    return interval != null
}
