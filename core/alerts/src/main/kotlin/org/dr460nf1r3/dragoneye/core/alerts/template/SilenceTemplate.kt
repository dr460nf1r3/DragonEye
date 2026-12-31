package org.dr460nf1r3.dragoneye.core.alerts.template

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.matcherProblem
import java.time.Duration
import java.time.Instant

/** A silence for work that repeats. The user who saves a silence from it is its creator, so it does not have one. */
@Serializable
public data class SilenceTemplate(
    /** A profile has only one template with this name. */
    val name: String,
    val matchers: List<LabelMatcher>,
    val minutes: Int,
    /** Can be empty, and the form of the silence then asks for it. */
    val comment: String,
) {
    /** False for what the app never saves. */
    val isValid: Boolean
        get() = name.isNotBlank() && matchers.matcherProblem() == null && minutes in 1..MAX_MINUTES

    public companion object {
        /** Ten years. Alertmanager has no limit, and nobody can type a longer one by mistake. */
        public const val MAX_MINUTES: Int = 10 * 365 * 24 * 60
    }
}

/** A silence that starts [now] and ends after the time of the template. */
public fun SilenceTemplate.toDraft(
    now: Instant,
    creator: String,
): SilenceDraft =
    SilenceDraft(
        matchers = matchers,
        end = now + Duration.ofMinutes(minutes.toLong()),
        creator = creator,
        comment = comment,
    )

/**
 * A template without a name. The server sets the start of a silence some milliseconds after the end was calculated, so
 * the time is rounded to whole minutes.
 */
public fun SilenceDraft.toTemplate(now: Instant): SilenceTemplate {
    val length = Duration.between(start ?: now, end) + Duration.ofSeconds(HALF_MINUTE)
    val minutes = length.toMinutes().coerceIn(minimumValue = 1, maximumValue = SilenceTemplate.MAX_MINUTES.toLong())
    return SilenceTemplate(name = "", matchers = matchers, minutes = minutes.toInt(), comment = comment)
}

private const val HALF_MINUTE = 30L
