package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ported from packages/grafana-data/src/transformations/transformers/joinShared.ts of Grafana 13.4.0 (Apache-2.0). */
@Serializable
internal enum class JoinMode {
    /** One row for each key. If a key is several times in a frame, its last row wins. */
    @SerialName("outer")
    OUTER,

    /** One row for each pair of rows with the same key. */
    @SerialName("inner")
    INNER,

    /** As [INNER], and also the rows without a partner. */
    @SerialName("outerTabular")
    OUTER_TABULAR,
}
