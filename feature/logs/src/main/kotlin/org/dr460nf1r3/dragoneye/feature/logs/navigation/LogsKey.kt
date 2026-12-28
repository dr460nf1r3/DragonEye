package org.dr460nf1r3.dragoneye.feature.logs.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The log screen. It runs the query of the [link] at once if there is one. */
@Serializable
data class LogsKey(
    val link: LogLink? = null,
) : NavKey
