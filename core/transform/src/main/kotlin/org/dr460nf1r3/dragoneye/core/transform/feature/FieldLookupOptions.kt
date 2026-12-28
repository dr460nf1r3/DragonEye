package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable

@Serializable
internal data class FieldLookupOptions(
    val lookupField: String? = null,
    /** The path of the table with the places. */
    val gazetteer: String? = null,
)
