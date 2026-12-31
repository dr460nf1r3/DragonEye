package org.dr460nf1r3.dragoneye.feature.assistant.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Changes the connection with this [id], which is the value of a `ConnectionId`. */
@Serializable
internal data class ConnectionKey(
    val id: String,
) : NavKey
