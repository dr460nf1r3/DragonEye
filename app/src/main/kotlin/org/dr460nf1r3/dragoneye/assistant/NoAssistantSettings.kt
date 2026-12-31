package org.dr460nf1r3.dragoneye.assistant

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** A phone that keeps no connection. */
internal object NoAssistantSettings : AssistantSettings {
    private val failure = Outcome.Failure(StackError.StorageFailed)

    override val connections: Flow<List<ModelConnection>> = flowOf(emptyList())

    override fun choice(profile: ProfileId): Flow<AssistantChoice> = flowOf(AssistantChoice())

    override suspend fun save(connection: ModelConnection): Outcome<Unit> = failure

    override suspend fun delete(id: ConnectionId): Outcome<Unit> = failure

    override suspend fun update(
        profile: ProfileId,
        change: (AssistantChoice) -> AssistantChoice,
    ): Outcome<Unit> = failure
}
