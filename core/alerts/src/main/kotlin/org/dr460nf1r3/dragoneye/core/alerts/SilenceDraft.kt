package org.dr460nf1r3.dragoneye.core.alerts

import java.time.Instant

/** What the app sends to create a silence, or to change the silence with the [id]. */
public data class SilenceDraft(
    val matchers: List<LabelMatcher>,
    val end: Instant,
    val creator: String,
    val comment: String,
    val id: SilenceId? = null,
    /** Null starts the silence with the clock of the server, so a wrong clock of the phone does not delay it. */
    val start: Instant? = null,
    val annotations: Map<String, String> = emptyMap(),
)

public fun SilenceDraft.matches(alert: Alert): Boolean = matchers.all { it.matches(alert.labels) }

/** An empty set means that the server accepts the draft. */
public fun SilenceDraft.problemsAt(now: Instant): Set<SilenceProblem> =
    buildSet {
        if (!matchers.all(LabelMatcher::isValid)) {
            add(SilenceProblem.INVALID_MATCHER)
        } else if (matchers.all { it.matches(emptyMap()) }) {
            add(SilenceProblem.MATCHES_EVERYTHING)
        }
        if (end <= maxOf(a = now, b = start ?: now)) add(SilenceProblem.ENDS_TOO_EARLY)
        if (comment.isBlank()) add(SilenceProblem.NO_COMMENT)
        if (creator.isBlank()) add(SilenceProblem.NO_CREATOR)
    }
