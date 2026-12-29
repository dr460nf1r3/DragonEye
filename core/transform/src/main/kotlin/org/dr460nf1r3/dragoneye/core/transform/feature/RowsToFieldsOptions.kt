package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable

@Serializable
internal data class RowsToFieldsOptions(
    val mappings: List<FieldMapping> = emptyList(),
)
