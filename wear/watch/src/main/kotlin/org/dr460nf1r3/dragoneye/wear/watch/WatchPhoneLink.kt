package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.wear.PHONE_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.PhoneAnswer
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.SyncProof
import javax.inject.Inject

internal class WatchPhoneLink
    @Inject
    constructor(
        private val dataLayer: WatchDataLayer,
    ) : PhoneLink {
        override val proof: Flow<SyncProof?> =
            dataLayer.items(SyncProof.ITEM_PATH).map { items ->
                items.mapNotNull(SyncProof::decode).maxByOrNull { it.writtenAt }
            }

        override suspend fun ask(): PhoneAnswer {
            val phone = dataLayer.phoneWith(PHONE_CAPABILITY) ?: return PhoneAnswer.NoPhone
            return when (val reply = dataLayer.request(phone, SyncProof.REQUEST_PATH)) {
                is Reply.Content -> PhoneAnswer.from(reply.bytes)
                is Reply.Failed -> PhoneAnswer.Failed(reply.code)
            }
        }
    }
