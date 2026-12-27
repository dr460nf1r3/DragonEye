package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors

/** Uses the only distributor without a question, as the real one does. */
class FakePushDistributors(
    vararg installed: PushDistributor,
) : PushDistributors {
    val installed = installed.toMutableList()
    private var chosen: PushDistributor? = null

    override suspend fun installed(): List<PushDistributor> = installed

    override suspend fun current(): PushDistributor? = chosen ?: installed.singleOrNull()

    override suspend fun choose(distributor: PushDistributor) {
        chosen = distributor
    }
}
