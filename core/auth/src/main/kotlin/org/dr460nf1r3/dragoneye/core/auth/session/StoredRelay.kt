package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret

/** Another relay must never get the [token], so it belongs to the [url] that the profile had. */
@Serializable
internal data class StoredRelay(
    val url: String,
    val token: Secret,
)
