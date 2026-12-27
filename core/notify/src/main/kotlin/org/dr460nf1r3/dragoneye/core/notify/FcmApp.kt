package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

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
)
