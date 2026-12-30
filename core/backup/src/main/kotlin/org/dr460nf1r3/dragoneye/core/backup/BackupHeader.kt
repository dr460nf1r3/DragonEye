package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

internal const val FORMAT = 1

/** A newer format can have other keys, so the app reads this first. */
@Serializable
internal data class BackupHeader(
    @SerialName("format")
    val version: Int,
)
