package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The history and the saved queries of the active profile. */
@Serializable
data object QueryLogKey : NavKey
