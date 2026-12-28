package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The mark of karma and kthxbye. Alertmanager has no acknowledgement of its own. */
internal const val ACKNOWLEDGEMENT_MARK: String = "ACK!"

/** A silence that Alertmanager has. It keeps an expired one for some days. */
@Serializable
public data class Silence(
    val id: SilenceId,
    val matchers: List<LabelMatcher>,
    @Serializable(InstantSerializer::class)
    val start: Instant,
    @Serializable(InstantSerializer::class)
    val end: Instant,
    /** The text that the client sent. Alertmanager does not check it. */
    val creator: String,
    val comment: String,
    /** Another tool can set these. The app only keeps them. */
    val annotations: Map<String, String>,
    val state: SilenceState,
) {
    val isAcknowledgement: Boolean
        get() = comment.startsWith(ACKNOWLEDGEMENT_MARK)

    public fun toDraft(): SilenceDraft =
        SilenceDraft(
            matchers = matchers,
            end = end,
            creator = creator,
            comment = comment,
            id = id,
            start = start,
            annotations = annotations,
        )
}
