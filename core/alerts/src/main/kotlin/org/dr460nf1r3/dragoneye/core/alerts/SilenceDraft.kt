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

public fun SilenceDraft.matches(alert: Alert): Boolean = matchers.matchAll(alert.labels)

/** An empty set means that the server accepts the draft. The [knownStart] is the one of the silence that it changes. */
public fun SilenceDraft.problemsAt(
    now: Instant,
    knownStart: Instant? = null,
): Set<SilenceProblem> =
    buildSet {
        matchers.matcherProblem()?.let(::add)
        if (end <= maxOf(a = now, b = start ?: now)) add(SilenceProblem.ENDS_TOO_EARLY)
        if (start != null && start != knownStart && start < now) add(SilenceProblem.STARTS_TOO_EARLY)
        if (comment.isBlank()) add(SilenceProblem.NO_COMMENT)
        if (creator.isBlank()) add(SilenceProblem.NO_CREATOR)
    }

/** Why Alertmanager would refuse a silence with these matchers, or null. */
public fun List<LabelMatcher>.matcherProblem(): SilenceProblem? =
    when {
        !all(LabelMatcher::isValid) -> SilenceProblem.INVALID_MATCHER
        matchAll(emptyMap()) -> SilenceProblem.MATCHES_EVERYTHING
        else -> null
    }
