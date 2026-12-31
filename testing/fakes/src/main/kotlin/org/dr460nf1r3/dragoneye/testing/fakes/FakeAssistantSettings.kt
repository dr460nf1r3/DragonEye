package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError

class FakeAssistantSettings(
    /** Each profile is known if it is null. */
    private val profiles: ProfileStore? = null,
) : AssistantSettings {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    override val connections = MutableStateFlow(emptyList<ModelConnection>())
    private val choices = MutableStateFlow(emptyMap<ProfileId, AssistantChoice>())

    override fun choice(profile: ProfileId): Flow<AssistantChoice> = choices.map { it[profile] ?: AssistantChoice() }

    override suspend fun save(connection: ModelConnection): Outcome<Unit> =
        error.orElse {
            connections.update { all ->
                val place = all.indexOfFirst { it.id == connection.id }
                if (place < 0) all + connection else all.toMutableList().also { it[place] = connection }
            }
        }

    override suspend fun delete(id: ConnectionId): Outcome<Unit> =
        error.orElse {
            connections.update { all -> all.filterNot { it.id == id } }
            choices.update { all -> all.mapValues { (_, choice) -> choice.checked() } }
        }

    override suspend fun update(
        profile: ProfileId,
        change: (AssistantChoice) -> AssistantChoice,
    ): Outcome<Unit> =
        (if (isKnown(profile)) error else StackError.StorageFailed).orElse {
            choices.update { it + (profile to change(it[profile] ?: AssistantChoice()).checked()) }
        }

    private fun AssistantChoice.checked() =
        if (connections.value.any { it.id == connection }) this else copy(connection = null)

    private suspend fun isKnown(profile: ProfileId) =
        profiles == null || profiles.profiles.first().any { it.id == profile }
}
