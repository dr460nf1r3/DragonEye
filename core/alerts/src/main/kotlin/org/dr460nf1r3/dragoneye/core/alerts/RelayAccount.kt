package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable

/**
 * The answer of the relay to `GET` [PATH]: the user to whom the token belongs. The app and the relay have separate
 * updates, so a new property needs a default value.
 */
@Serializable
public data class RelayAccount(
    val name: String,
    /** The devices that the user has now. */
    val devices: Int,
    val maxDevices: Int,
    val scope: AlertScope,
    /** True for the access token of the relay, which more than one person can have. */
    val isShared: Boolean = false,
) {
    public companion object {
        public const val PATH: String = "/api/v1/account"
    }
}
