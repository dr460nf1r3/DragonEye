package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

public interface AssistantSettings {
    public val connections: Flow<List<ModelConnection>>

    public fun choice(profile: ProfileId): Flow<AssistantChoice>

    /** Adds the connection, or replaces the one with the same ID. */
    public suspend fun save(connection: ModelConnection): Outcome<Unit>

    /** Also turns the assistant off for each profile that uses the connection. */
    public suspend fun delete(id: ConnectionId): Outcome<Unit>

    /** Two changes at the same time are both kept. */
    public suspend fun update(
        profile: ProfileId,
        change: (AssistantChoice) -> AssistantChoice,
    ): Outcome<Unit>
}
