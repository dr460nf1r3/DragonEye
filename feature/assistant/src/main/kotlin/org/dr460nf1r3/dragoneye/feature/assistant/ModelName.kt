package org.dr460nf1r3.dragoneye.feature.assistant

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.HttpsServer

private const val USUAL_PORT = 443

/** What a screen shows of a connection. It has no key. */
@Immutable
internal data class ModelName(
    val id: ConnectionId,
    val model: String,
    val server: String,
    val isAnthropic: Boolean,
)

internal fun ModelConnection.name(): ModelName =
    ModelName(id = id, model = model, server = serverName(address), isAnthropic = format == ApiFormat.ANTHROPIC)

/** The server of the [address] as the user must recognize it. An unusual port can be another server. */
internal fun serverName(address: String): String =
    HttpsServer.parse(address)?.run { if (port == USUAL_PORT) host else "$host:$port" } ?: address
