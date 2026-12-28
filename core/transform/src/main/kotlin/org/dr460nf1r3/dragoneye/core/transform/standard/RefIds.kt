package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** Ported from packages/grafana-data/src/transformations/transformers/utils.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun dynamicRefId(
    id: String,
    frames: List<Frame>,
): String = frames.joinToString(separator = "-", prefix = "$id-") { it.refId }

/**
 * Names a frame that the step did not change, so the filter of a later step still finds it. Several frames keep their
 * names, because the filter would then find all of them.
 * Ported from packages/grafana-data/src/transformations/transformers/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun List<Frame>.withStaticRefId(refId: String?): List<Frame> =
    if (refId.isNullOrEmpty() || size != 1) this else map { it.copy(refId = refId) }
