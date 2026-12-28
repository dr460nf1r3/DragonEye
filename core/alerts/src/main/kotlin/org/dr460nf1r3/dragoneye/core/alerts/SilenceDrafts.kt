package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Makes the silences that need no form. */
public class SilenceDrafts(
    private val clock: Clock,
) {
    /** Silences the [alerts] for the short time of the [rules], so an alert that nobody corrected comes back. */
    public fun acknowledge(
        alerts: List<Alert>,
        creator: String,
        rules: SilenceRules,
        note: String = "",
    ): SilenceDraft? =
        silence(
            alerts = alerts,
            end = clock.instant() + rules.acknowledgement,
            creator = creator,
            comment = "$ACKNOWLEDGEMENT_MARK ${note.trim().ifEmpty { "Acknowledged with DragonEye" }}",
        )

    /**
     * Uses the labels that all [alerts] share, so it can also match other alerts. Null if there is no such label,
     * because the silence would then match everything.
     */
    public fun silence(
        alerts: List<Alert>,
        end: Instant,
        creator: String,
        comment: String,
    ): SilenceDraft? {
        val shared = alerts.map { it.labels.entries }.reduceOrNull { one, other -> one.intersect(other) }.orEmpty()
        val matchers = shared.map { (name, value) -> LabelMatcher(name = name, value = value) }
        return if (matchers.isEmpty()) {
            null
        } else {
            SilenceDraft(matchers = matchers, end = end, creator = creator, comment = comment)
        }
    }

    /** Continues from the end of the silence, or from now if it is over. */
    public fun extend(
        silence: Silence,
        by: Duration,
    ): SilenceDraft {
        val now = clock.instant()
        val draft = silence.toDraft()
        return if (silence.state == SilenceState.EXPIRED || silence.end <= now) {
            draft.copy(id = null, start = null, end = now + by)
        } else {
            draft.copy(end = silence.end + by)
        }
    }
}
