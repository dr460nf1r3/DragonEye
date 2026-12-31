package org.dr460nf1r3.dragoneye.feature.assistant.setup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.KeyHeader
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.HttpsServer

private const val SCHEME = "://"
private const val HTTPS = "https"
private const val VERSION_PATH = "/v1"

/** What the user typed. The key is not in it, because Android writes the form to the saved state. */
@Serializable
internal data class ConnectionForm(
    val format: FormFormat = FormFormat.ANTHROPIC,
    val address: String = "",
    val model: String = "",
    val isBearer: Boolean = false,
    val areUserCertificatesTrusted: Boolean = false,
) {
    val server: HttpsServer? get() = HttpsServer.parse(baseAddress())
}

/** An own address stays, and the one of the other provider does not. */
internal fun ConnectionForm.withFormat(changed: FormFormat): ConnectionForm =
    copy(format = changed, address = if (baseAddress() == format.address) changed.address else address)

internal fun ModelConnection.toForm(): ConnectionForm =
    ConnectionForm(
        format = if (format == ApiFormat.ANTHROPIC) FormFormat.ANTHROPIC else FormFormat.OPENAI,
        address = address,
        model = model,
        isBearer = keyHeader == KeyHeader.BEARER,
        areUserCertificatesTrusted = areUserCertificatesTrusted,
    )

internal fun ConnectionForm.toConnection(
    id: ConnectionId,
    key: ApiKey?,
): ModelConnection =
    ModelConnection(
        id = id,
        format = format.request,
        address = baseAddress(),
        model = model.trim(),
        key = key,
        keyHeader = if (isBearer) KeyHeader.BEARER else KeyHeader.OF_FORMAT,
        areUserCertificatesTrusted = areUserCertificatesTrusted,
    )

internal fun ConnectionForm.problemOfAddress(): AddressProblem? =
    when {
        address.isBlank() -> AddressProblem.MISSING
        !baseAddress().startsWith(HTTPS + SCHEME, ignoreCase = true) -> AddressProblem.NOT_HTTPS
        server == null -> AddressProblem.NOT_AN_ADDRESS
        else -> null
    }

// The documentation of many servers gives the address with the version of the API, and each request adds it itself.
internal fun ConnectionForm.baseAddress(): String {
    val typed =
        address
            .trim()
            .trimEnd('/')
            .removeSuffix(VERSION_PATH)
            .trimEnd('/')
    return if (SCHEME in typed) typed else HTTPS + SCHEME + typed
}
