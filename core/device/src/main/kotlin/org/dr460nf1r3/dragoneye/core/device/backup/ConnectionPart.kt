package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.assistant.connection.isValid
import org.dr460nf1r3.dragoneye.core.backup.SettingPart
import org.dr460nf1r3.dragoneye.core.device.settings.FileAssistantSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then

/** It leaves out a connection that no request can use, because the app could not read the whole backup with it. */
internal class ConnectionPart(
    private val settings: FileAssistantSettings,
) : SettingPart<SavedConnections> {
    override val name: String = "assistant"
    override val format: KSerializer<SavedConnections> = SavedConnections.serializer()

    override fun isValid(content: SavedConnections): Boolean = content.areValid

    override suspend fun read(): Outcome<SavedConnections> =
        settings.savedConnections().then { all -> Outcome.Success(SavedConnections(all.filter { it.isValid })) }

    override suspend fun replace(content: SavedConnections): Outcome<Unit> =
        settings.replaceConnections(content.connections)
}
