package org.dr460nf1r3.dragoneye.feature.settings.navigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.ui.navigation.OwnerlessKey

/** The [id] is the value of a `ProfileId`. */
@Serializable
data class ProfileKey(
    val id: String,
) : OwnerlessKey
