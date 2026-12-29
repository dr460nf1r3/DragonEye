package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val EXEMPLAR = "exemplar"

/**
 * Exemplars are annotations and not a series in Grafana. A chart of the app does not draw them, so they are left out.
 * The type of a frame decides nothing else here. Ported from
 * packages/grafana-data/src/transformations/transformers/convertFrameType.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class FrameTypeOptions(
    val targetType: String? = null,
)

internal val CONVERT_FRAME_TYPE: StepReader =
    stepWith<FrameTypeOptions> { frames, _ -> if (targetType == EXEMPLAR) emptyList() else frames }
