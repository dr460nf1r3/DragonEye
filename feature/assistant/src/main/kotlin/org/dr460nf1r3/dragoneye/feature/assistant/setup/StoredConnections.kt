package org.dr460nf1r3.dragoneye.feature.assistant.setup

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.HttpsServer
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.assistant.name
import java.util.UUID

/** What the phone has, for the page that edits the connection with this [id], or adds one if it is null. */
internal class StoredConnections(
    private val id: String?,
    private val settings: AssistantSettings,
) {
    private var all = emptyList<ModelConnection>()
    private var newId = freshId()

    /** The connection that the page edits. */
    val edited: ModelConnection? get() = find { it.value == id }

    /** Calls [onChange] after each change, also of another page. */
    suspend fun follow(onChange: () -> Unit) {
        settings.connections.collect { stored ->
            all = stored
            onChange()
        }
    }

    suspend fun load() {
        all = settings.connections.first()
    }

    fun find(isWanted: (ConnectionId) -> Boolean): ModelConnection? = all.find { isWanted(it.id) }

    /** The key only goes to the server for which the user typed it. */
    fun connectionOf(
        form: ConnectionForm,
        typedKey: String,
    ): ModelConnection {
        val key = if (typedKey.isBlank()) edited?.takeIf { form.isFor(it) }?.key else ApiKey(typedKey.trim())
        return form.toConnection(id = edited?.id ?: newId, key = key)
    }

    /** The user agreed to the server of the connection that they edit. Another server is another agreement. */
    fun isAgreed(connection: ModelConnection): Boolean = edited?.let { connection.toForm().isFor(it) } == true

    fun describe(editing: ConnectState.Editing): ConnectState.Editing =
        editing.copy(
            offered = if (editing.isNew) all.map { it.name() } else emptyList(),
            hasStoredKey = edited?.let { it.key != null && editing.form.isFor(it) } == true,
        )

    /**
     * A new connection also turns the assistant on for the [profile]. Another server turns it off for each other
     * profile with the connection. The end of the page does not stop it.
     */
    suspend fun write(
        connection: ModelConnection,
        profile: ProfileId,
    ): Outcome<Unit> =
        withContext(NonCancellable) {
            val saved = if (connection in all) Outcome.Success(Unit) else settings.save(connection, agreedBy = profile)
            saved.then {
                if (id == null) {
                    settings.update(profile) { choice -> choice.copy(connection = connection.id) }
                } else {
                    Outcome.Success(Unit)
                }
            }
        }

    /** The next form is for another connection. */
    suspend fun awaitOff(profile: ProfileId) {
        newId = freshId()
        settings.choice(profile).first { it.connection == null }
    }
}

internal fun freshId(): ConnectionId = ConnectionId(UUID.randomUUID().toString())

internal fun ConnectionForm.isFor(connection: ModelConnection): Boolean =
    server != null && server == HttpsServer.parse(connection.address)
