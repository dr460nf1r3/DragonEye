package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Google Play services wait one minute for the answer, and an undo can wait for its action. */
internal val REQUEST_LIMIT: Duration = 8.seconds

/**
 * Answers the watch. Google Play services only deliver the message of an app with the same ID and signature, but each
 * field still counts as unknown input.
 */
public class WatchRequests
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val actions: WatchActions,
        private val refresh: WatchRefresh,
    ) {
        /**
         * Calls [reply] one time, as soon as the end is known, and then reads the changed alerts before it returns. The
         * [content] can be anything, and the version of the answer tells the watch which app is too old.
         */
        public suspend fun answer(
            content: ByteArray,
            reply: (ByteArray) -> Unit,
        ) {
            val request = WatchFormat.decode(WatchRequest.serializer(), content) as? Decoded.Content
            val end = request?.let { endOf(it.value) } ?: ActionEnd(WatchAnswer.Refused(Refusal.INVALID))
            reply(WatchFormat.encode(WatchAnswer.serializer(), end.answer))
            end.change?.let { refresh.follow(it) }
        }

        private suspend fun endOf(request: WatchRequest): ActionEnd =
            when (request) {
                is WatchRequest.Act -> actions.act(request)
                is WatchRequest.Undo -> actions.undo(request)
                is WatchRequest.Refresh -> ActionEnd(read(request))
            }

        private suspend fun read(request: WatchRequest.Refresh): WatchAnswer {
            val wanted = profiles.profiles.first().filter { request.profile == null || it.id == request.profile }
            val end = request.after?.let { actions.close(it) }
            val isUnknown = request.after != null && end == null
            val answers = coroutineScope { wanted.map { async { refresh.refresh(it) } }.awaitAll() }
            return answers.failure()
                ?: answers.singleOrNull()?.takeUnless { isUnknown }?.notBefore(end)
                ?: if (answers.isEmpty()) WatchAnswer.Refused(Refusal.NO_PROFILE) else WatchAnswer.Refreshed()
        }
    }

private fun WatchAnswer.notBefore(end: Instant?): WatchAnswer =
    if (this is WatchAnswer.Refreshed) copy(validFrom = listOfNotNull(validFrom, end).maxOrNull()) else this

// The item of a profile has the reason of each other failure, so this one is the first to say.
private fun List<WatchAnswer>.failure(): WatchAnswer? =
    find { it == WatchAnswer.NotWritten } ?: find { it !is WatchAnswer.Refreshed }
