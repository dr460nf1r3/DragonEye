package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class PartitionOptions(
    /** The names of the fields whose values split the frame. */
    val fields: Set<String> = emptySet(),
    val naming: Naming = Naming(),
    @SerialName("keepFields")
    val areFieldsKept: Boolean = false,
) {
    /** With [areLabels], the values are labels and the name of the frame stays. The rest is for the name of a frame. */
    @Serializable
    internal data class Naming(
        @SerialName("asLabels")
        val areLabels: Boolean = true,
        @SerialName("append")
        val isAppended: Boolean = false,
        @SerialName("withNames")
        val isWithNames: Boolean = false,
        val separator1: String = "=",
        val separator2: String = " ",
    )
}
