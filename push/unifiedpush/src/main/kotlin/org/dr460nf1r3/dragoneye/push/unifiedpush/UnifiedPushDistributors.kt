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

        /** Saves the only distributor, so it stays the current one after the user installs another one. */
        override suspend fun current(): PushDistributor? {
            val installed = connector.installed()
            val saved = connector.saved()
            return installed.find { it.packageName == saved } ?: installed.singleOrNull()?.also { choose(it) }
        }

        override suspend fun choose(distributor: PushDistributor) {
            connector.save(distributor.packageName)
        }
    }
