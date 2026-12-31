package org.dr460nf1r3.dragoneye.feature.assistant.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The part of the prompt that the user can edit. */
@Serializable
internal data object InstructionsKey : NavKey
