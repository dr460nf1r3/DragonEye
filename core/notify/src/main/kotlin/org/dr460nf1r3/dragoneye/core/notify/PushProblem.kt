package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/** Why a profile with a relay gets no messages. */
@Serializable
public enum class PushProblem {
    /** There is no distributor that the user chose and the relay offers no FCM, or the [PushChoice] is not possible. */
    NOT_AVAILABLE,
    RELAY_UNREACHABLE,

    /** The access token is missing or wrong, or the relay is too old for push messages. */
    RELAY_REFUSED,

    /** The user or the relay has no place for another device. */
    TOO_MANY_DEVICES,

    /** The relay has too many requests or an error of its own. The next sync tries it again. */
    RELAY_BUSY,

    /** The push service could not register the app. The next sync tries it again. */
    SERVICE_FAILED,

    /** The distributor needs the user, for example for a login. */
    ACTION_REQUIRED,

    /** The distributor ended the registration. */
    UNREGISTERED,
}
