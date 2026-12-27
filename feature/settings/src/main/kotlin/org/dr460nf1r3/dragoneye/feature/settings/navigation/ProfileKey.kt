package org.dr460nf1r3.dragoneye.feature.settings.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The [id] is the value of a `ProfileId`. */
@Serializable
data class ProfileKey(
    val id: String,
) : NavKey
