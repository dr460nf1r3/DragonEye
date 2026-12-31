package org.dr460nf1r3.dragoneye.feature.logs.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace

/** The lines around one line, without the filters of the query that found it. */
@Serializable
data class SurroundingKey(
    val place: LinePlace,
) : NavKey
