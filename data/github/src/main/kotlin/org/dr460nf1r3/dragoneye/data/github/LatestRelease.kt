package org.dr460nf1r3.dragoneye.data.github

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The part of the answer that the app reads. */
@Serializable
internal data class LatestRelease(
    @SerialName("tag_name") val version: String,
    @SerialName("body") val changes: String? = null,
)
