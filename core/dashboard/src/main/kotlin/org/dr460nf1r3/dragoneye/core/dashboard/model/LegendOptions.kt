package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class LegendOptions(
    val isVisible: Boolean,
    val isTable: Boolean,
    val calculations: List<ReduceOptions.Calculation>,
)
