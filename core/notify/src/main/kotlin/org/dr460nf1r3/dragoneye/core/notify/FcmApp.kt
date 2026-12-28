package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

private val API_KEY = Regex("A[A-Za-z0-9_-]{38}")

/**
 * The Android app in the Firebase project of the operator, as `google-services.json` names it. These values only
 * identify the project. The key that can send is in the service account file, which never leaves the relay.
 */
@Serializable
public data class FcmApp(
    val projectId: String,
    val applicationId: String,
    val apiKey: String,
    val senderId: String,
) {
    /**
     * Has each value in the format that the Firebase SDK wants. The SDK checks them on a thread of its own and throws
     * there, which ends the process.
     */
    val isUsable: Boolean
        get() = projectId.isNotBlank() && senderId.isNotBlank() && ':' in applicationId && API_KEY.matches(apiKey)
}
