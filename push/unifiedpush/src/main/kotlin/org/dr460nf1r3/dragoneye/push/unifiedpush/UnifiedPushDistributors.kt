package org.dr460nf1r3.dragoneye.push.unifiedpush

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors
import javax.inject.Inject

internal class UnifiedPushDistributors
    @Inject
    constructor(
        private val connector: Connector,
    ) : PushDistributors {
        override suspend fun installed(): List<PushDistributor> = connector.installed()

        override suspend fun current(): PushDistributor? {
            val saved = connector.saved()
            return connector.installed().find { it.packageName == saved }
        }

        override suspend fun choose(distributor: PushDistributor) {
            connector.save(distributor.packageName)
        }
    }
