package org.dr460nf1r3.dragoneye.assistant

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest

/** A client that sends nothing. */
internal object NoModelClient : ModelClient {
    override fun answer(request: ModelRequest): Flow<ModelEvent> = emptyFlow()

    override suspend fun models(connection: ModelConnection): ModelList = ModelList.Failed(ModelFailure.Unreachable)

    override suspend fun check(connection: ModelConnection): ConnectionCheck =
        ConnectionCheck.Failed(ModelFailure.Unreachable)
}
