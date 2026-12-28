package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Which token of an OIDC login the app sends to Grafana. */
@Serializable
public enum class BearerToken {
    @SerialName("access")
    ACCESS,

    @SerialName("id")
    ID,
}
