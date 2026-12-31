package org.dr460nf1r3.dragoneye.core.assistant.model

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection

/** The model server of a connection. It never gets a login of the stack. */
public interface ModelClient {
    /** Each collection sends the request, and its end cancels it. */
    public fun answer(request: ModelRequest): Flow<ModelEvent>

    public suspend fun models(connection: ModelConnection): ModelList

    /**
     * Asks a short question that needs a tool. A compatible server can lack a request of its format, so the result has
     * the connection that works.
     */
    public suspend fun check(connection: ModelConnection): ConnectionCheck
}
