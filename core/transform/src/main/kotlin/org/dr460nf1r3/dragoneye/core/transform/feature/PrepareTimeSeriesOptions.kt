package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable

@Serializable
internal data class PrepareTimeSeriesOptions(
    /** One of `wide`, `long`, `multi` and `many`, which is the old name of `multi`. */
    val format: String? = null,
)
