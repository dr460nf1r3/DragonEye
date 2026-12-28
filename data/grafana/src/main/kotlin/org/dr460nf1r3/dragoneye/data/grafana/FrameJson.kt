package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** A data frame. The [Content.values] has one list for each field of the [Schema]. */
@Serializable
internal data class FrameJson(
    val schema: Schema = Schema(),
    val data: Content = Content(),
) {
    @Serializable
    data class Schema(
        val name: String? = null,
        val meta: JsonObject? = null,
        val fields: List<FieldJson> = emptyList(),
    )

    @Serializable
    data class FieldJson(
        val name: String = "",
        val type: String = "",
        val labels: Map<String, String>? = null,
        val config: JsonObject? = null,
    ) {
        /** A plugin has the texts of an enumeration here, and Grafana itself has them next to the values. */
        val enumeration: List<String>?
            get() = if (type == "enum") config?.run { group("type").group("enum").texts("text") } else null
    }

    @Serializable
    data class Content(
        val values: List<List<JsonElement>> = emptyList(),
        val entities: List<Entities?>? = null,
        val enums: List<List<String>?>? = null,
    )

    /** The rows that have a value that JSON cannot express. */
    @Serializable
    data class Entities(
        @SerialName("NaN")
        val notNumbers: List<Int> = emptyList(),
        @SerialName("Inf")
        val infinities: List<Int> = emptyList(),
        @SerialName("NegInf")
        val negativeInfinities: List<Int> = emptyList(),
        @SerialName("Undef")
        val missing: List<Int> = emptyList(),
    )
}
