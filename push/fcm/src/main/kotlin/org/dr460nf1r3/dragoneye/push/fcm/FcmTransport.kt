package org.dr460nf1r3.dragoneye.push.fcm

import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.FcmApp
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import javax.inject.Inject

private val API_KEY = Regex("""A[\w-]{38}""")

/**
 * Registers the app one time for all profiles, and [FcmService] gets the endpoint. An installation has one Firebase
 * project, so the project of the first profile stays until no profile uses it.
 *
 * The values of a relay must have the format that the SDK wants. It checks them on a thread of its own and throws
 * there, which ends the process.
 */
internal class FcmTransport
    @Inject
    constructor(
        private val firebase: FirebaseSdk,
        private val preferences: FcmPreferences,
        private val events: PushEvents,
        private val threads: FcmThreads,
        private val logger: Logger,
    ) : PushTransport {
        override val way: PushWay = PushWay.FCM

        override suspend fun isAvailable(offer: PushOffer): Boolean = threads.run { usableApp(offer) != null }

        override suspend fun register(
            profile: ProfileId,
            offer: PushOffer,
        ) {
            threads.run {
                val app = usableApp(offer)
                if (app == null) {
                    events.onProblem(profile, way, PushProblem.NOT_AVAILABLE)
                } else {
                    val profiles = preferences.registration?.profiles.orEmpty() + profile
                    preferences.registration = FcmRegistration(app, profiles)
                    firebase.start(app)
                    if (!firebase.register()) events.onProblem(profile = null, way, PushProblem.SERVICE_FAILED)
                }
            }
        }

        override suspend fun unregister(profile: ProfileId) {
            threads.run {
                val registration = preferences.registration
                if (registration != null && profile in registration.profiles) leave(registration, profile)
            }
        }

        private suspend fun leave(
            registration: FcmRegistration,
            profile: ProfileId,
        ) {
            val others = registration.profiles - profile
            preferences.registration = registration.copy(profiles = others).takeIf { others.isNotEmpty() }
            if (others.isEmpty()) {
                firebase.start(registration.app)
                if (!firebase.unregister()) logger.warn("Firebase did not end the registration")
            }
        }

        private fun usableApp(offer: PushOffer): FcmApp? =
            offer.fcm?.takeIf { it.isComplete() && firebase.isSupported && isProjectFree(it) }

        private fun isProjectFree(app: FcmApp): Boolean {
            val current = preferences.registration?.app
            return current == null || current.projectId == app.projectId
        }

        private fun FcmApp.isComplete(): Boolean =
            projectId.isNotBlank() && senderId.isNotBlank() && ':' in applicationId && API_KEY.matches(apiKey)
    }
