package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable

/** What the user chose for one field. Without [handlerKey], the field has no meaning. */
@Serializable
internal data class FieldMapping(
    val fieldName: String? = null,
    val reducerId: String? = null,
    val handlerKey: String? = null,
    val handlerArguments: Arguments? = null,
) {
    @Serializable
    internal data class Arguments(
        val threshold: Threshold? = null,
    )

    @Serializable
    internal data class Threshold(
        val color: String? = null,
    )
}
