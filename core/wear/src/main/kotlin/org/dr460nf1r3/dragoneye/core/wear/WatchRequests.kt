package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

// An undo at the last moment still has to travel.
private val WAIT = UNDO_FOR + 2.seconds

/**
 * Answers the watch. Google Play services only deliver the message of an app with the same ID and signature, but each
 * field still counts as unknown input.
 */
@Singleton
public class WatchRequests
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val permission: WatchPermission,
        private val work: WatchWork,
    ) {
        // The actions that the user can still take back. Who removes one decides if it runs.
        private val waiting = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

        /**
         * Ends within the minute that Google Play services wait. The [content] can be anything, and the version of the
         * answer tells the watch which app is too old.
         */
        public suspend fun answer(content: ByteArray): ByteArray {
            val request = WatchFormat.decode(WatchRequest.serializer(), content) as? Decoded.Content
            val answer = request?.let { answerTo(it.value) } ?: WatchAnswer.Refused(Refusal.INVALID)
            return WatchFormat.encode(WatchAnswer.serializer(), answer)
        }

        private suspend fun answerTo(request: WatchRequest): WatchAnswer =
            when (request) {
                is WatchRequest.Act -> act(request)
                is WatchRequest.Undo -> undo(request)
                is WatchRequest.Refresh -> find(request.profile)?.let { work.refresh(it) } ?: NoProfile
            }

        // The settings can change while the action waits.
        private suspend fun act(request: WatchRequest.Act): WatchAnswer =
            refusalOf(request) ?: when (isDue(request.id)) {
                null -> WatchAnswer.Refused(Refusal.INVALID)
                false -> WatchAnswer.TakenBack
                true -> refusalOf(request) ?: find(request.profile)?.let { work.act(it, request) } ?: NoProfile
            }

        private suspend fun refusalOf(request: WatchRequest.Act): WatchAnswer? =
            when {
                !request.alert.isValid -> WatchAnswer.Refused(Refusal.INVALID)
                find(request.profile) == null -> NoProfile
                else -> permission.refusalFor(request.lock)?.let(WatchAnswer::Refused)
            }

        // False if the user took the action back. Null if the ID waits already.
        private suspend fun isDue(id: String): Boolean? {
            val undo = CompletableDeferred<Unit>()
            if (waiting.putIfAbsent(id, undo) != null) return null
            var isDue = false
            try {
                withTimeoutOrNull(WAIT) { undo.await() }
            } finally {
                isDue = waiting.remove(id, undo)
            }
            return isDue
        }

        private fun undo(request: WatchRequest.Undo): WatchAnswer {
            val action = waiting.remove(request.id) ?: return WatchAnswer.TooLate
            action.complete(Unit)
            return WatchAnswer.TakenBack
        }

        private suspend fun find(id: ProfileId): Profile? = profiles.profiles.first().find { it.id == id }

        private companion object {
            val NoProfile = WatchAnswer.Refused(Refusal.NO_PROFILE)
        }
    }
