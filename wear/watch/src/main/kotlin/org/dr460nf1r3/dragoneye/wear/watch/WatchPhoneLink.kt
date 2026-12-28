package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

// Google Play services would wait for a minute.
private val LIMIT = 20.seconds

internal class WatchPhoneLink
    @Inject
    constructor(
        private val dataLayer: WatchDataLayer,
    ) : PhoneLink {
        override val data: Flow<PhoneData> = dataLayer.items(WatchPaths.ITEMS).map(PhoneData::from)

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
