package org.dr460nf1r3.dragoneye.wear.phone

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchOutlet
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import javax.inject.Inject

/** A watch can have two phones, and the Data Layer shows the items of both. This phone only touches its own. */
internal class DataLayerOutlet
    @Inject
    constructor(
        private val dataLayer: PhoneDataLayer,
    ) : WatchOutlet {
        override suspend fun hasWatch(): Boolean = !dataLayer.watches().isNullOrEmpty()

        override suspend fun items(): Map<ProfileId, WatchAlerts?> {
            val own = dataLayer.ownNode() ?: return emptyMap()
            return dataLayer
                .items(node = own, prefix = WatchPaths.ITEMS)
                .mapNotNull { (path, content) -> WatchPaths.profileOf(path)?.to(WatchAlerts.decode(content)) }
                .toMap()
        }

        override suspend fun write(alerts: WatchAlerts): Boolean =
            dataLayer.put(WatchPaths.itemOf(alerts.profile), alerts.toBytes())

        override suspend fun delete(profile: ProfileId) {
            dataLayer.ownNode()?.let { dataLayer.delete(node = it, path = WatchPaths.itemOf(profile)) }
        }
    }
