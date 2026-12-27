package org.dr460nf1r3.dragoneye.push.fcm

import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import javax.inject.Inject

/** Gives what [FcmService] receives to the app. */
internal class FcmInbox
    @Inject
    constructor(
        private val firebase: FirebaseSdk,
        private val preferences: FcmPreferences,
        private val events: PushEvents,
        private val threads: FcmThreads,
        private val logger: Logger,
    ) {
        /** Android can start the process for a message, and the SDK then has no project yet. */
        fun start() {
            preferences.registration?.let { firebase.start(it.app) }
        }

        fun onRegistered(installation: String) {
            val endpoint = PushEndpoint.Fcm(installation)
            finish {
                if (endpoint.isValid) {
                    events.onEndpoint(profile = null, endpoint)
                } else {
                    events.onProblem(profile = null, endpoint.way, PushProblem.SERVICE_FAILED)
                }
            }
        }

        fun onMessage(data: Map<String, String>) {
            val text = data[PushMessage.DATA_KEY]
            if (text == null) {
                logger.warn("A message of FCM has no text of a relay")
            } else {
                finish { events.onMessage(text) }
            }
        }

        fun onMessagesLost() {
            finish { events.onMessagesLost(PushWay.FCM) }
        }

        // The log does not get the exception, because its text can have the endpoint or the message.
        private fun finish(work: suspend () -> Unit) {
            when (threads.finish(work)) {
                FcmThreads.End.DONE -> Unit
                FcmThreads.End.SLOW -> logger.warn("The work for a message of FCM is slow")
                FcmThreads.End.FAILED -> logger.warn("The work for a message of FCM failed")
            }
        }
    }
