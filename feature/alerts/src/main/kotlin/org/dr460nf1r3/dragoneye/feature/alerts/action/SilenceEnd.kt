package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import java.time.Instant

@Immutable
internal sealed interface SilenceEnd {
    data class After(
        val period: SilencePeriod,
    ) : SilenceEnd

    data class At(
        val moment: Instant,
    ) : SilenceEnd
}

internal fun SilenceEnd.from(now: Instant): Instant =
    when (this) {
        is SilenceEnd.After -> now + period.duration
        is SilenceEnd.At -> moment
    }
