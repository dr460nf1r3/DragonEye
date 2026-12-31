package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.afterSave
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

@Serializable
internal data class StoredAssistant(
    val connections: List<ModelConnection> = emptyList(),
    val choices: Map<ProfileId, AssistantChoice> = emptyMap(),
)

/** Null if the user chose nothing. A connection that is not there counts as an assistant that is off. */
internal fun StoredAssistant.choiceOf(profile: ProfileId): AssistantChoice? {
    val choice = choices[profile]
    return if (connections.any { it.id == choice?.connection }) choice else choice?.copy(connection = null)
}

/** The place in the list stays, because the user knows it. */
internal fun StoredAssistant.with(
    connection: ModelConnection,
    agreedBy: ProfileId?,
): StoredAssistant {
    val isNew = connections.none { it.id == connection.id }
    val all = connections.map { if (it.id == connection.id) connection else it }
    return StoredAssistant(
        connections = if (isNew) all + connection else all,
        choices = choices.afterSave(changed = connection, before = connections, agreedBy = agreedBy),
    )
}

internal fun StoredAssistant.without(id: ConnectionId): StoredAssistant =
    StoredAssistant(
        connections = connections.filterNot { it.id == id },
        choices = choices.mapValues { (_, choice) -> if (choice.connection == id) choice.off() else choice },
    )

/**
 * The choice is about the profile and not about the user, so it stays without a session. After a change of the address
 * the model would get the data of another stack, so the user must turn the assistant on again.
 */
internal fun StoredAssistant.after(
    profile: ProfileId,
    end: ProfileEnd,
): StoredAssistant =
    when (end) {
        ProfileEnd.DELETED -> copy(choices = choices - profile)
        ProfileEnd.MOVED -> choices[profile]?.let { copy(choices = choices + (profile to it.off())) } ?: this
        ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> this
    }

private fun AssistantChoice.off() = copy(connection = null)
