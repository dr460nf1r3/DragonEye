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

        override suspend fun items(): Map<ProfileId, WatchAlerts?>? {
            val items =
                dataLayer.ownNode()?.let { dataLayer.items(node = it, prefix = WatchPaths.ITEMS) } ?: return null
            return items
                .mapNotNull { (path, content) -> WatchPaths.profileOf(path)?.to(WatchAlerts.decode(content)) }
                .toMap()
        }

        override suspend fun write(alerts: WatchAlerts): Boolean =
            dataLayer.put(WatchPaths.itemOf(alerts.profile), alerts.toBytes())

        override suspend fun delete(profile: ProfileId): Boolean {
            val node = dataLayer.ownNode() ?: return false
            return dataLayer.delete(node, WatchPaths.itemOf(profile))
        }
    }
