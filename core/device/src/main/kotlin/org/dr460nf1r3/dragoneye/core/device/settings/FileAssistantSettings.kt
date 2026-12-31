package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.changedBy
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * The connections belong to the phone and the choices to a profile. The [profiles] are the stored ones, because a
 * store that deletes the choice with its profile needs this one.
 */
internal class FileAssistantSettings(
    storage: SealedStorage,
    private val profiles: ProfileStore,
    private val pending: Flow<Set<PendingEnd>>,
    private val logger: Logger,
) : AssistantSettings,
    ProfileData {
    private val file = storage.open(CONTENT, JsonDataSerializer(serializer<StoredAssistant>(), StoredAssistant()))
    private val stored = file.data.whenReadable(logger, CONTENT, StoredAssistant())

    override val connections: Flow<List<ModelConnection>> = stored.map { it.connections }.distinctUntilChanged()

    override fun choice(profile: ProfileId): Flow<AssistantChoice> =
        combine(stored, pending) { stored, ends -> stored.choiceOf(profile, ends) ?: AssistantChoice() }
            .distinctUntilChanged()

    override suspend fun save(
        connection: ModelConnection,
        agreedBy: ProfileId?,
    ): Outcome<Unit> = file.save(logger, CONTENT) { it.with(connection, agreedBy) }

    override suspend fun delete(id: ConnectionId): Outcome<Unit> = file.save(logger, CONTENT) { it.without(id) }

    override suspend fun update(
        profile: ProfileId,
        change: (AssistantChoice) -> AssistantChoice,
    ): Outcome<Unit> {
        val ends = pending.first()
        return file.saveOf(profile = profile, profiles = profiles, logger = logger, content = CONTENT) { stored ->
            val choice = (stored.choiceOf(profile, ends) ?: AssistantChoice()).changedBy(change)
            stored.copy(choices = stored.choices + (profile to choice))
        }
    }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> = file.save(logger, CONTENT) { it.after(profile, end) }

    /** Fails if the phone cannot read them, so a backup without them is not possible. */
    suspend fun savedConnections(): Outcome<List<ModelConnection>> =
        file.data.read(logger, CONTENT).then { Outcome.Success(it.connections) }

    suspend fun replaceConnections(connections: List<ModelConnection>): Outcome<Unit> =
        file.save(logger, CONTENT) { it.copy(connections = connections) }

    /** Null if the user chose nothing for the [profile]. */
    suspend fun savedChoice(profile: ProfileId): Outcome<AssistantChoice?> {
        val ends = pending.first()
        return file.data.read(logger, CONTENT).then { Outcome.Success(it.choiceOf(profile, ends)) }
    }

    /** For a restored [profile], which gets its place in the list of the profiles only after its choice. */
    suspend fun addChoice(
        profile: ProfileId,
        choice: AssistantChoice,
    ): Outcome<Unit> = file.save(logger, CONTENT) { it.copy(choices = it.choices + (profile to choice)) }

    private fun StoredAssistant.choiceOf(
        profile: ProfileId,
        ends: Set<PendingEnd>,
    ): AssistantChoice? = ends.endsOf(profile).fold(this) { left, end -> left.after(profile, end) }.choiceOf(profile)

    private companion object {
        const val CONTENT = "assistant"
    }
}
