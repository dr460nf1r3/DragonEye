package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.update.UpdateChoice

/** The answer of the user to the question about the update check. The last check belongs to one phone. */
@Serializable
internal data class UpdateAnswer(
    val choice: UpdateChoice,
)
