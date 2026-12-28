package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.core.wear.afterFailedRead
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

// Google Play services would wait for a minute.
private val LIMIT = 20.seconds

private val FIRST_PAUSE = 1.seconds
private val LONGEST_PAUSE = 1.minutes

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchPhoneLink
    @Inject
    constructor(
        private val dataLayer: WatchDataLayer,
    ) : PhoneLink {
        // Only in memory. The tile and the app are in one process, so each one knows what the other one read.
        @Volatile private var last: PhoneData = PhoneData.Missing

        /** Reads all items after each event, and again after a failure, which can hide the end of an alert. */
        override val data: Flow<PhoneData> =
            dataLayer.changes(WatchPaths.ITEMS).transformLatest {
                var pause = FIRST_PAUSE
                var items = dataLayer.items(WatchPaths.ITEMS)
                while (items == null) {
                    emit(last.afterFailedRead())
                    delay(pause)
                    pause = (pause * 2).coerceAtMost(LONGEST_PAUSE)
                    items = dataLayer.items(WatchPaths.ITEMS)
                }
                last = PhoneData.from(items)
                emit(last)
            }

        override suspend fun send(request: WatchRequest): PhoneReply {
            val phone = dataLayer.phoneWith(PHONE_CAPABILITY) ?: return PhoneReply.NoPhone
            val answer =
                withTimeoutOrNull(LIMIT) { dataLayer.request(phone, WatchPaths.REQUEST, request.toBytes()) }
            return answer?.let(PhoneReply::from) ?: PhoneReply.NoAnswer
        }

        override suspend fun open(target: PhoneTarget): Boolean {
            val phone = dataLayer.phoneWith(PHONE_CAPABILITY) ?: return false
            return withTimeoutOrNull(LIMIT) { dataLayer.open(phone, target.toUri()) } ?: false
        }
    }
