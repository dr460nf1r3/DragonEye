package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.stepWith

// Without the name of a field, the first time field joins the frames.
@Serializable
internal data class JoinByField(
    val byField: String? = null,
    val mode: JoinMode = JoinMode.OUTER,
    val refId: String? = null,
    /** Keeps a frame without the field, so a later join can use it. */
    @SerialName("keepUnjoinedFrames")
    val hasUnjoinedFrames: Boolean = false,
)

/** Ported from packages/grafana-data/src/transformations/transformers/joinByField.ts of Grafana 13.4.0 (Apache-2.0). */
internal val JOIN_BY_FIELD =
    stepWith<JoinByField> { frames, _ -> if (frames.size > 1) joined(frames) else frames.withStaticRefId(refId) }

private fun JoinByField.joined(frames: List<Frame>): List<Frame> {
    val matcher = byField?.ifEmpty { null }?.let(Matcher::ByName)
    val isKey: FieldTest? = matcher?.let { { field, frame -> it.matches(field, frame, frames) } }
    val (joinable, others) =
        if (isKey == null || !hasUnjoinedFrames) {
            frames to emptyList()
        } else {
            frames.partition { frame -> frame.fields.any { isKey(it, frame) } }
        }
    val result = joinFrames(joinable, isKey = isKey, mode = mode)
    return if (result == null) {
        frames
    } else {
        listOf(result.copy(refId = refId ?: dynamicRefId("joinByField", joinable))) + others
    }
}
