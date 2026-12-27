package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/**
 * What a phone needs to register with the push services of a relay, which answers a `GET` at [PATH] with it. None of
 * the values is a secret. A new property needs a default value, because the app and the relay have separate updates.
 */
@Serializable
public data class PushOffer(
    /** The public key with which the relay signs for UnifiedPush, as an uncompressed point in base64url. */
    val vapidKey: String,
    /** Null if the operator has no Firebase project. */
    val fcm: FcmApp? = null,
) {
    public companion object {
        public const val PATH: String = "/api/v1/push"
    }
}
