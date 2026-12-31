package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest

/** Gives the answers of the test, one for each request, and keeps the requests. */
class FakeModelClient : ModelClient {
    val requests = mutableListOf<ModelRequest>()

    /** The connections that the app checked or whose models it asked for. */
    val asked = mutableListOf<ModelConnection>()
    var models: ModelList = ModelList.Known(emptyList())

    /** A check that works leaves the connection as it is. */
    var check: (ModelConnection) -> ConnectionCheck = { ConnectionCheck.Works(it) }
    private val answers = ArrayDeque<Flow<ModelEvent>>()

    /** A flow that does not end is a model that still answers. */
    fun willAnswer(events: Flow<ModelEvent>) {
        answers += events
    }

    fun willAnswer(vararg events: ModelEvent) {
        willAnswer(flowOf(*events))
    }

    /** A request without an answer of the test is a connection that broke. */
    override fun answer(request: ModelRequest): Flow<ModelEvent> =
        flow {
            requests += request
            emitAll(answers.removeFirstOrNull() ?: flowOf(ModelEvent.Failed(ModelFailure.Interrupted)))
        }

    override suspend fun models(connection: ModelConnection): ModelList {
        asked += connection
        return models
    }

    override suspend fun check(connection: ModelConnection): ConnectionCheck {
        asked += connection
        return check.invoke(connection)
    }
}
