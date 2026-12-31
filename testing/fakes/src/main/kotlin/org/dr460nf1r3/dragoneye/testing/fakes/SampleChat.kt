package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatConnection
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatSetup
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

private const val QUESTION = "What is wrong?"

/** A chat with one question. */
fun sampleChat(
    id: String = "chat",
    profile: ProfileId = SAMPLE_PROFILE.id,
): Chat =
    Chat(
        id = ChatId(id),
        profile = profile,
        startedAt = Instant.EPOCH,
        title = QUESTION,
        setup =
            ChatSetup(
                connection =
                    ChatConnection(
                        id = ConnectionId("model"),
                        format = ApiFormat.ANTHROPIC,
                        address = "https://model.example.org",
                        model = "sample",
                    ),
                prompt = "Help the operator.",
                access = Access.READ_ONLY,
                tools = listOf(ToolName.LIST_ALERTS),
            ),
        messages = listOf(ModelMessage.User(QUESTION)),
        turns = listOf(ChatTurn(QUESTION, texts = listOf("Nothing."), end = TurnEnd.Completed)),
    )
