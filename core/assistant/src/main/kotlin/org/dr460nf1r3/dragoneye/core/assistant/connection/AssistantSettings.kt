package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

public interface AssistantSettings {
    public val connections: Flow<List<ModelConnection>>

    public fun choice(profile: ProfileId): Flow<AssistantChoice>

    /**
     * Adds the connection, or replaces the one with the same ID. If its server is another one, the same write turns the
     * assistant off for each profile that uses the connection, except for [agreedBy]. The user of this profile agreed
     * to send the data to the new server, and nobody asked for the others. Its access is read only again, and the
     * investigations of new alerts are off for all of them.
     */
    public suspend fun save(
        connection: ModelConnection,
        agreedBy: ProfileId? = null,
    ): Outcome<Unit>

    /** Also turns the assistant off for each profile that uses the connection. */
    public suspend fun delete(id: ConnectionId): Outcome<Unit>

    /** Two changes at the same time are both kept. Another connection sets the access and the
     * investigations back ([changedBy]). */
    public suspend fun update(
        profile: ProfileId,
        change: (AssistantChoice) -> AssistantChoice,
    ): Outcome<Unit>
}
