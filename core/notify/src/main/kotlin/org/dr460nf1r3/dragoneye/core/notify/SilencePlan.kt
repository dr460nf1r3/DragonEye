package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import java.time.Duration
import java.time.Instant

/** What the display must show and remove, so that the user sees each silence that ends soon once. */
public data class SilencePlan(
    val show: List<SilenceNotification>,
    val cancel: Set<SilenceId>,
    /** The state after the changes, with the end that the user saw. */
    val shown: Map<SilenceId, Instant>,
    /** When the next silence ends soon. Null if there is none. */
    val next: Instant?,
)

/** Leaves out a silence that is not longer than the [lead], because the user just created it and knows its end. */
internal fun planSilences(
    silences: List<Silence>,
    shown: Map<SilenceId, Instant>,
    lead: Duration,
    now: Instant,
    delivery: Delivery,
): SilencePlan {
    val (soon, later) =
        silences
            .filter { it.state != SilenceState.EXPIRED && it.end > now && Duration.between(it.start, it.end) > lead }
            .partition { it.end - lead <= now }
    val state = soon.associate { it.id to it.end }
    return SilencePlan(
        show =
            soon.filter { shown[it.id] != it.end }.map { silence ->
                val isKnown = silence.id in shown
                SilenceNotification(
                    silence = silence,
                    delivery = if (isKnown) Delivery.SILENT else delivery,
                    isUpdateOnly = isKnown,
                )
            },
        cancel = shown.keys - state.keys,
        shown = state,
        next = later.minOfOrNull { it.end - lead },
    )
}
