package org.dr460nf1r3.dragoneye.data.assistant

import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolDescription

private const val TOOL = "connection_check"
private const val METHOD_NOT_ALLOWED = 405
private const val NO_TOOLS = "does not support tools"

// The tool does nothing, and the app never runs it. Some models refuse a forced call, so the question asks for it.
private val CHECK =
    ToolDescription(
        name = TOOL,
        description = "Reports that tools work. It has no effect.",
        schema = jsonOf("type" to "object", "properties" to jsonOf()),
    )
private val QUESTION = ModelMessage.User("Call the tool $TOOL one time. Do not write anything else.")

/** A server without `/v1/responses` gets the older request, and the result then has this format. */
internal suspend fun checkedConnection(
    connection: ModelConnection,
    lastEventOf: suspend (ModelRequest) -> ModelEvent,
): ConnectionCheck {
    val first = resultOf(connection, lastEventOf)
    if (connection.format != ApiFormat.OPENAI_RESPONSES || !first.isAboutPath()) return first
    val second = resultOf(connection.copy(format = ApiFormat.OPENAI_CHAT), lastEventOf)
    return if (second.isAboutPath() && first.hasMessage()) first else second
}

private suspend fun resultOf(
    connection: ModelConnection,
    lastEventOf: suspend (ModelRequest) -> ModelEvent,
): ConnectionCheck {
    val request =
        ModelRequest(connection = connection, prompt = "", tools = listOf(CHECK), messages = listOf(QUESTION))
    return when (val event = lastEventOf(request)) {
        is ModelEvent.Failed -> {
            ConnectionCheck.Failed(if (event.failure.isAboutTools()) ModelFailure.NoTools else event.failure)
        }

        is ModelEvent.Finished -> {
            val hasCall = event.answer.calls.any { it.name == TOOL }
            if (hasCall) ConnectionCheck.Works(connection) else ConnectionCheck.Failed(ModelFailure.NoTools)
        }

        is ModelEvent.TextAdded -> {
            ConnectionCheck.Failed(ModelFailure.Interrupted)
        }
    }
}

private fun ModelFailure.isAboutTools() = this is ModelFailure.Server && message.orEmpty().contains(NO_TOOLS)

// An unknown model has the same status as an unknown path, and only its text says which one it is.
private fun ConnectionCheck.isAboutPath(): Boolean {
    val failure = (this as? ConnectionCheck.Failed)?.failure
    return failure is ModelFailure.NotFound || (failure as? ModelFailure.Server)?.status == METHOD_NOT_ALLOWED
}

private fun ConnectionCheck.hasMessage(): Boolean =
    ((this as? ConnectionCheck.Failed)?.failure as? ModelFailure.NotFound)?.message != null
