package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class HeatmapStepOptions(
    @SerialName("keepOriginalData")
    val isOriginalKept: Boolean = false,
)
