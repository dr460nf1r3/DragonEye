package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Where a panel does not show a field. See [FieldOptions] for null. */
@Serializable
public data class FieldVisibility(
    val isHidden: Boolean? = null,
    val isHiddenInLegend: Boolean? = null,
    val isHiddenInTooltip: Boolean? = null,
)
