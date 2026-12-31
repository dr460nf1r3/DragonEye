package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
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
     * The time from the start to the [end], which [countedFrom] keeps up to date. Null if the end is a chosen time, or
     * the one of a silence that exists.
     */
    val period: SilencePeriod? = null,
)

internal fun SilenceFormStart.toForm(): SilenceForm =
    SilenceForm(
        matchers = draft.matchers,
        start = draft.start.takeUnless { hasStarted },
        end = draft.end,
        creator = draft.creator,
        comment = draft.comment,
        period = period,
    )

/** The period of a silence that starts later counts from its start, and each other one from [now]. */
internal fun SilenceForm.countedFrom(now: Instant): SilenceForm =
    period?.let { copy(end = (start ?: now) + it.duration) } ?: this

/** Keeps the parts of the [opened] form that the user cannot change. A space in the value of a label has a meaning. */
internal fun SilenceForm.toDraft(opened: SilenceFormStart): SilenceDraft =
    opened.draft.copy(
        matchers = matchers.map { it.copy(name = it.name.trim()) },
        start = if (opened.hasStarted) opened.draft.start else start,
        end = end,
        creator = creator.trim(),
        comment = comment.trim(),
    )
