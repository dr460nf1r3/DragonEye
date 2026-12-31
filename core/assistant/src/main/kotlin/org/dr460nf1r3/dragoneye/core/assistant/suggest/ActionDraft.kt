package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import java.time.Instant

/** The silence that the action saves at the moment [now]. The form of a silence can start with it. */
public fun SuggestedAction.SavesSilence.toDraft(
    creator: String,
    now: Instant,
): SilenceDraft =
    when (this) {
        is SuggestedAction.Acknowledge -> {
            SilenceDraft(matchers = matchers, end = now + minutes(minutes), creator = creator, comment = comment)
        }

        is SuggestedAction.CreateSilence -> {
            SilenceDraft(matchers = matchers, end = now + minutes(minutes), creator = creator, comment = comment)
        }

        is SuggestedAction.ChangeSilence -> {
            val end = minutes?.let { now + minutes(it) } ?: before.end
            before.toDraft().copy(matchers = matchers, end = end, comment = comment)
        }

        is SuggestedAction.ExtendSilence -> {
            before.toDraft().copy(end = before.end + minutes(minutes))
        }
    }
