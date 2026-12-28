package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay

/** Records what a transport reports. */
class FakePushEvents : PushEvents {
    val endpoints = mutableListOf<Pair<ProfileId?, PushEndpoint>>()
    val problems = mutableListOf<Triple<ProfileId?, PushWay, PushProblem>>()
    val messages = mutableListOf<String?>()

    override suspend fun onEndpoint(
        profile: ProfileId?,
        endpoint: PushEndpoint,
    ) {
        endpoints += profile to endpoint
    }

    override suspend fun onProblem(
        profile: ProfileId?,
        way: PushWay,
        problem: PushProblem,
    ) {
        problems += Triple(profile, way, problem)
    }

    override suspend fun onMessage(text: String) {
        messages += text
    }

    override suspend fun onMessagesLost(way: PushWay) {
        messages += null
    }
}
