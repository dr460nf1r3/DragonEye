package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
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
)

internal fun SilenceDraft.toForm(): SilenceForm =
    SilenceForm(matchers = matchers, end = end, creator = creator, comment = comment)

/** Keeps the parts of the [base] that the form does not show. A space in the value of a label has a meaning. */
internal fun SilenceForm.toDraft(base: SilenceDraft): SilenceDraft =
    base.copy(
        matchers = matchers.map { it.copy(name = it.name.trim()) },
        end = end,
        creator = creator.trim(),
        comment = comment.trim(),
    )
