package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable

/** A model on a server that the user chose. It belongs to the phone, and more than one profile can use it. */
@Serializable
public data class ModelConnection(
    val id: ConnectionId,
    val format: ApiFormat,
    /** The HTTPS address without the path of a request, for example `https://api.anthropic.com`. */
    val address: String,
    val model: String,
    /** Null for a server that needs none. */
    val key: ApiKey? = null,
    val keyHeader: KeyHeader = KeyHeader.OF_FORMAT,
    val areUserCertificatesTrusted: Boolean = false,
)
