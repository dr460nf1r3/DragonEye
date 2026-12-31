package org.dr460nf1r3.dragoneye.core.assistant

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.changedBy
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

internal val CONNECTION =
    ModelConnection(
        id = ConnectionId("model"),
        format = ApiFormat.ANTHROPIC,
        address = "https://model.example.org",
        model = "first",
        key = ApiKey("sk-secret"),
    )

/** Each profile can suggest changes with the [CONNECTION] until the test changes it. */
internal class StoredSettings : AssistantSettings {
    override val connections = MutableStateFlow(listOf(CONNECTION))
    val choices = MutableStateFlow(emptyMap<ProfileId, AssistantChoice>())

    override fun choice(profile: ProfileId): Flow<AssistantChoice> = choices.map { it[profile] ?: DEFAULT }

    override suspend fun save(
        connection: ModelConnection,
        agreedBy: ProfileId?,
    ): Outcome<Unit> {
        connections.update { all -> all.map { if (it.id == connection.id) connection else it } }
        return Outcome.Success(Unit)
    }

    override suspend fun delete(id: ConnectionId): Outcome<Unit> {
        connections.update { all -> all.filterNot { it.id == id } }
        return Outcome.Success(Unit)
    }

    override suspend fun update(
        profile: ProfileId,
        change: (AssistantChoice) -> AssistantChoice,
    ): Outcome<Unit> {
        choices.update { it + (profile to (it[profile] ?: DEFAULT).changedBy(change)) }
        return Outcome.Success(Unit)
    }

    private companion object {
        val DEFAULT = AssistantChoice(connection = CONNECTION.id, access = Access.SUGGEST_CHANGES)
    }
}
