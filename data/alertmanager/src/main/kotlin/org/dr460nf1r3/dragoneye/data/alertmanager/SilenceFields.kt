package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The body that creates or changes a silence. */
@Serializable
internal data class SilenceFields(
    private val createdBy: String,
    private val comment: String,
    private val annotations: Map<String, String>,
    private val id: String? = null,
    private val matchers: List<MatcherFields>,
    @Serializable(InstantSerializer::class)
    private val startsAt: Instant,
    @Serializable(InstantSerializer::class)
    private val endsAt: Instant,
) {
    constructor(draft: SilenceDraft) : this(
        id = draft.id?.value,
        matchers = draft.matchers.map(::MatcherFields),
        startsAt = draft.start ?: Instant.EPOCH,
        endsAt = draft.end,
        createdBy = draft.creator,
        comment = draft.comment,
        annotations = draft.annotations,
    )
}
