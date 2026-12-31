package org.dr460nf1r3.dragoneye.shell

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAssistantSettings

private val CONNECTION =
    ModelConnection(
        id = ConnectionId("local"),
        format = ApiFormat.OPENAI_CHAT,
        address = "https://models.example.org",
        model = "llama",
    )

/** One connection for the [chosen] profile. The shell only reads. */
internal class ChosenAssistant : AssistantSettings by FakeAssistantSettings() {
    val chosen = MutableStateFlow<ProfileId?>(null)
    val connectionLeft = MutableStateFlow(true)

    override val connections: Flow<List<ModelConnection>> =
        connectionLeft.map { if (it) listOf(CONNECTION) else emptyList() }

    override fun choice(profile: ProfileId): Flow<AssistantChoice> =
        chosen.map { AssistantChoice(CONNECTION.id.takeIf { _ -> it == profile }) }
}
