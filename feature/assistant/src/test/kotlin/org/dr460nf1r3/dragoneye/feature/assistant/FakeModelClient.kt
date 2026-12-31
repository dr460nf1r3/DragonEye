package org.dr460nf1r3.dragoneye.feature.assistant

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest

/** The setup asks no question of a chat. */
internal class FakeModelClient : ModelClient {
    val checked = mutableListOf<ModelConnection>()
    val listed = mutableListOf<ModelConnection>()
    var onCheck: suspend (ModelConnection) -> ConnectionCheck = { ConnectionCheck.Works(it) }
    var onModels: suspend (ModelConnection) -> ModelList = { ModelList.Known(emptyList()) }

    override fun answer(request: ModelRequest): Flow<ModelEvent> = error("The setup has no chat")

    override suspend fun models(connection: ModelConnection): ModelList {
        listed += connection
        return onModels(connection)
    }

    override suspend fun check(connection: ModelConnection): ConnectionCheck {
        checked += connection
        return onCheck(connection)
    }
}
