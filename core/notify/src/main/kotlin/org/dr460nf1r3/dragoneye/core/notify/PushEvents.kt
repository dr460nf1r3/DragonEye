package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * What a [PushTransport] reports. FCM has one endpoint for the whole app, so its profile is null, and the event is then
 * for each profile that uses this way.
 */
public interface PushEvents {
    public suspend fun onEndpoint(
        profile: ProfileId?,
        endpoint: PushEndpoint,
    )

    public suspend fun onProblem(
        profile: ProfileId?,
        way: PushWay,
        problem: PushProblem,
    )

    /** Takes the text of the relay after the decryption, and does not wait for a network. */
    public suspend fun onMessage(text: String)

    /** The service dropped messages, for example because the phone was off for a long time. */
    public suspend fun onMessagesLost(way: PushWay)
}
