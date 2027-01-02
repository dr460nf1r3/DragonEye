package org.dr460nf1r3.dragoneye.core.assistant.connection

import org.dr460nf1r3.dragoneye.core.model.HttpsServer
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * The choices after the [changed] connection replaced the one of [before] with the same ID. The rule of
 * [AssistantSettings.save] is only here, so each store has the same one. The user agreed to the access of the old
 * server, so [agreedBy] starts with read only. The others do too when they choose a connection again
 * ([changedBy]). Nobody agreed that the app sends data to the new server by itself, so the investigations are off for
 * all of them.
 */
public fun Map<ProfileId, AssistantChoice>.afterSave(
    changed: ModelConnection,
    before: List<ModelConnection>,
    agreedBy: ProfileId?,
): Map<ProfileId, AssistantChoice> {
    val replaced = before.find { it.id == changed.id }
    return if (replaced == null || changed.hasServerOf(replaced)) {
        this
    } else {
        mapValues { (profile, choice) ->
            when {
                choice.connection != changed.id -> choice
                profile == agreedBy -> choice.forAnotherServer()
                else -> choice.forAnotherServer().copy(connection = null, access = choice.access)
            }
        }
    }
}

private fun ModelConnection.hasServerOf(other: ModelConnection): Boolean {
    val server = HttpsServer.parse(address)
    return server != null && server == HttpsServer.parse(other.address)
}
