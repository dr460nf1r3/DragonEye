package org.dr460nf1r3.dragoneye.feature.assistant

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

internal class FakeAssistantSettings(
    vararg initial: ModelConnection,
) : AssistantSettings {
    private val stored = MutableStateFlow(initial.toList())
    private val choices = MutableStateFlow(emptyMap<ProfileId, AssistantChoice>())

    /** Each change fails with it while it is not null. */
    var error: StackError? = null

    val saved: List<ModelConnection> get() = stored.value

    override val connections: Flow<List<ModelConnection>> = stored

    override fun choice(profile: ProfileId): Flow<AssistantChoice> = choices.map { it[profile] ?: AssistantChoice() }

    override suspend fun save(connection: ModelConnection): Outcome<Unit> =
        write { stored.update { list -> list.filterNot { it.id == connection.id } + connection } }

    override suspend fun delete(id: ConnectionId): Outcome<Unit> =
        write {
            stored.update { list -> list.filterNot { it.id == id } }
            choices.update { map ->
                map.mapValues { (_, choice) -> if (choice.connection == id) choice.copy(connection = null) else choice }
            }
        }

    override suspend fun update(
        profile: ProfileId,
        change: (AssistantChoice) -> AssistantChoice,
    ): Outcome<Unit> = write { choices.update { it + (profile to change(it[profile] ?: AssistantChoice())) } }

    fun choiceOf(profile: ProfileId): AssistantChoice = choices.value[profile] ?: AssistantChoice()

    fun choose(
        profile: ProfileId,
        choice: AssistantChoice,
    ) {
        choices.update { it + (profile to choice) }
    }

    private fun write(change: () -> Unit): Outcome<Unit> {
        error?.let { return Outcome.Failure(it) }
        change()
        return Outcome.Success(Unit)
    }
}
