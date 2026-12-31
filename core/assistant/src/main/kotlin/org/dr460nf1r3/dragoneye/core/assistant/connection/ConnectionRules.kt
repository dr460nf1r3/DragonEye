package org.dr460nf1r3.dragoneye.core.assistant.connection

import org.dr460nf1r3.dragoneye.core.model.HttpsServer

/** False for an address that is not only the HTTPS address of a server, with or without a path. */
public val ModelConnection.hasValidAddress: Boolean get() = HttpsServer.parse(address) != null

/** False for a key that is not possible in an HTTP header. */
public val ModelConnection.hasValidKey: Boolean get() = key?.value.orEmpty().all { it in '!'..'~' }

/** Whether the app can ask the model of this connection. */
public val ModelConnection.isValid: Boolean
    get() = id.value.isNotBlank() && model.isNotBlank() && hasValidAddress && hasValidKey
