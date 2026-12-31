package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.toTemplate
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Duration
import java.time.Instant

/** What the user can change. */
@Immutable
@Serializable
internal data class SilenceForm(
    val matchers: List<LabelMatcher>,
    /** Null for now, which stays the time of the save. */
    @Serializable(InstantSerializer::class)
    val start: Instant? = null,
    @Serializable(InstantSerializer::class)
    val end: Instant,
    val creator: String,
    val comment: String,
    /**
     * The time from the start to the [end] if the user chose one, and then [countedFrom] keeps the end up to
     * date. Null if the end is a chosen time, or the one of a silence that exists.
     */
    val minutes: Int? = null,
)

internal fun SilenceFormStart.toForm(): SilenceForm =
    SilenceForm(
        matchers = draft.matchers,
        start = draft.start.takeUnless { hasStarted },
        end = draft.end,
        creator = draft.creator,
        comment = draft.comment,
        minutes = minutes,
    )

/** The duration of a silence that starts later counts from its start, and each other one from [now]. */
internal fun SilenceForm.countedFrom(now: Instant): SilenceForm =
    minutes?.let { copy(end = (start ?: now) + Duration.ofMinutes(it.toLong())) } ?: this

/** Keeps the parts of the [opened] form that the user cannot change. A space in the value of a label has a meaning. */
internal fun SilenceForm.toDraft(opened: SilenceFormStart): SilenceDraft =
    opened.draft.copy(
        matchers = matchers.map { it.copy(name = it.name.trim()) },
        start = if (opened.hasStarted) opened.draft.start else start,
        end = end,
        creator = creator.trim(),
        comment = comment.trim(),
    )

/** The template for more silences like this one. It keeps the chosen duration, because the time of the form goes on. */
internal fun SilenceForm.toTemplate(
    opened: SilenceFormStart,
    now: Instant,
): SilenceTemplate {
    val template = toDraft(opened).toTemplate(now)
    return minutes?.let { template.copy(minutes = it) } ?: template
}
