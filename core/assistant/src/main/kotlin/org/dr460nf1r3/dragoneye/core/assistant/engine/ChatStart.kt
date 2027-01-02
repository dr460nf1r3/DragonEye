package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatSetup
import org.dr460nf1r3.dragoneye.core.assistant.chat.forChat
import org.dr460nf1r3.dragoneye.core.assistant.chat.with
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.dr460nf1r3.dragoneye.core.assistant.prompt.AssistantPrompt
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.model.serverLine
import java.util.UUID

/** Reads the settings for a new chat and for each request. */
internal class ChatStart(
    private val services: ChatServices,
    private val toolbox: Toolbox,
    private val moments: Moments,
    private val rules: ChatRules = ChatRules(),
) {
    suspend fun chatFor(
        profile: Profile,
        question: String,
    ): Start {
        val choice = services.settings.choice(profile.id).first()
        val connection = choice.connection?.let { find(it) } ?: return Start.Refused(ChatProblem.OFF)
        val access = choice.access.coerceAtMost(rules.mostAccess)
        val setup =
            ChatSetup(
                connection = connection.forChat(),
                prompt = AssistantPrompt.complete(choice.prompt, profile, access),
                access = access,
                tools = toolbox.namesFor(profile, access) + rules.extraTools,
            )
        return Start.Ready(
            Chat(
                id = ChatId(UUID.randomUUID().toString()),
                profile = profile.id,
                startedAt = moments.now(),
                title = serverLine(question.trim()),
                setup = setup,
            ),
        )
    }

    /** Whether an earlier [chat] can go on. */
    suspend fun check(chat: Chat): Start =
        when (val request = requestFor(chat)) {
            is Request.Ready -> Start.Ready(chat)
            is Request.Refused -> Start.Refused(request.problem)
        }

    /** The messages are as they are in the [chat], because a server can refuse a changed history. */
    suspend fun requestFor(chat: Chat): Request {
        val profile = services.own.current()
        val choice = services.settings.choice(chat.profile).first()
        val connection = find(chat.setup.connection.id)?.let(chat.setup.connection::with)
        return when {
            profile?.id != chat.profile -> {
                Request.Refused(ChatProblem.NO_PROFILE)
            }

            choice.connection == null -> {
                Request.Refused(ChatProblem.OFF)
            }

            connection == null -> {
                Request.Refused(ChatProblem.CONNECTION_CHANGED)
            }

            else -> {
                val tools = toolbox.descriptions(chat.setup.tools)
                Request
                    .Ready(
                        ModelRequest(
                            connection = connection,
                            prompt = chat.setup.prompt,
                            tools = tools,
                            messages = chat.messages,
                        ),
                    )
            }
        }
    }

    private suspend fun find(id: ConnectionId): ModelConnection? =
        services.settings.connections
            .first()
            .find { it.id == id }

    sealed interface Start {
        data class Ready(
            val chat: Chat,
        ) : Start

        data class Refused(
            val problem: ChatProblem,
        ) : Start
    }

    sealed interface Request {
        data class Ready(
            val request: ModelRequest,
        ) : Request

        data class Refused(
            val problem: ChatProblem,
        ) : Request
    }
}
