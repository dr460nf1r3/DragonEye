package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors

/** Keeps the choice as long as the distributor is installed. */
class FakePushDistributors(
    vararg installed: PushDistributor,
) : PushDistributors {
    val installed = installed.toMutableList()
    private var chosen: PushDistributor? = null

    override suspend fun installed(): List<PushDistributor> = installed

    override suspend fun current(): PushDistributor? = chosen?.takeIf { it in installed }

    override suspend fun choose(distributor: PushDistributor) {
        chosen = distributor
    }
}
