package org.dr460nf1r3.dragoneye.push.fcm

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** The SDK calls it on a thread of its own, and Android can stop the process after each callback. */
internal class FcmService : FirebaseMessagingService() {
    private val inbox by lazy { EntryPointAccessors.fromApplication(this, Objects::class.java).inbox() }

    override fun onCreate() {
        super.onCreate()
        inbox.start()
    }

    override fun onRegistered(installationId: String) = inbox.onRegistered(installationId)

    /** Google gives a token only if the manifest does not turn the installation ID on, and the relay cannot use it. */
    @Deprecated("The installation ID replaced the token", ReplaceWith("onRegistered(token)"))
    override fun onNewToken(token: String) = inbox.onRegistered(token)

    override fun onMessageReceived(message: RemoteMessage) = inbox.onMessage(message.data)

    override fun onDeletedMessages() = inbox.onMessagesLost()

    /** An entry point and not an injected field, so a test needs no Hilt component. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface Objects {
        fun inbox(): FcmInbox
    }
}
