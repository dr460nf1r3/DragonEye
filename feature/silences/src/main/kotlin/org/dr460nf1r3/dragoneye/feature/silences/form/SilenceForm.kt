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
    @Serializable(InstantSerializer::class)
    val end: Instant,
    val creator: String,
    val comment: String,
    /** The choice that gave the [end]. Null if the end is a chosen time, or the one of a silence that exists. */
    val period: SilencePeriod? = null,
)

internal fun SilenceFormStart.toForm(): SilenceForm =
    SilenceForm(
        matchers = draft.matchers,
        end = draft.end,
        creator = draft.creator,
        comment = draft.comment,
        period = period,
    )

/** Keeps the parts of the [base] that the form does not show. A space in the value of a label has a meaning. */
internal fun SilenceForm.toDraft(base: SilenceDraft): SilenceDraft =
    base.copy(
        matchers = matchers.map { it.copy(name = it.name.trim()) },
        end = end,
        creator = creator.trim(),
        comment = comment.trim(),
    )
