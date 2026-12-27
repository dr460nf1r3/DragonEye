package org.dr460nf1r3.dragoneye.push.fcm

import org.dr460nf1r3.dragoneye.core.notify.FcmApp

internal val HOME_APP =
    FcmApp(
        projectId = "home-project",
        applicationId = "1:1000:android:0a",
        apiKey = "A" + "x".repeat(38),
        senderId = "1000",
    )
internal val OTHER_APP = HOME_APP.copy(projectId = "other", applicationId = "1:2000:android:0b", senderId = "2000")

/** Records the calls. It refuses a call before the start, as the SDK does. */
internal class FakeFirebase : FirebaseSdk {
    override var isSupported = true
    var app: FcmApp? = null
    var isReachable = true
    val calls = mutableListOf<String>()

    override fun start(app: FcmApp) {
        this.app = app
    }

    override suspend fun register(): Boolean = call("register")

    override suspend fun unregister(): Boolean = call("unregister")

    private fun call(name: String): Boolean {
        calls += "$name ${checkNotNull(app) { "Firebase did not start" }.projectId}"
        return isReachable
    }
}
