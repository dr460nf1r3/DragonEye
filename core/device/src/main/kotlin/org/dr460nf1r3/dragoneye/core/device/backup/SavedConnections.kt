package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.isValid

/** The connections to the models, with their keys. */
@Serializable
internal data class SavedConnections(
    val connections: List<ModelConnection>,
) {
    val areValid: Boolean
        get() = connections.all { it.isValid } && connections.distinctBy { it.id }.size == connections.size
}
