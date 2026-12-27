package org.dr460nf1r3.dragoneye.push.fcm

import org.dr460nf1r3.dragoneye.core.notify.FcmApp

/** The part of Firebase that this module uses. Without this border each test would send requests to Google. */
internal interface FirebaseSdk {
    /** Whether the phone has Google Play services. */
    val isSupported: Boolean

    /** Replaces an [app] with other values. Firebase needs it before each other call and before a message. */
    fun start(app: FcmApp)

    /** Firebase gives the installation ID to [FcmService]. False if the phone is not registered. */
    suspend fun register(): Boolean

    /** False if Google can still have the registration. */
    suspend fun unregister(): Boolean
}
