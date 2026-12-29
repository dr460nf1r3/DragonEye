package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ExtractFieldsOptions(
    val source: String? = null,
    val format: String? = null,
    val jsonPaths: List<Path> = emptyList(),
    val delimiter: String = ",",
    val regExp: String? = null,
    @SerialName("replace")
    val isReplacing: Boolean = false,
    @SerialName("keepTime")
    val isTimeKept: Boolean = false,
) {
    @Serializable
    internal data class Path(
        val path: String = "",
        val alias: String? = null,
    )
}
