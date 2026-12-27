package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors

/** Uses the only distributor without a question, and keeps it as long as it is installed. */
class FakePushDistributors(
    vararg installed: PushDistributor,
) : PushDistributors {
    val installed = installed.toMutableList()
    private var chosen: PushDistributor? = null

    override suspend fun installed(): List<PushDistributor> = installed

    override suspend fun current(): PushDistributor? =
        chosen?.takeIf { it in installed } ?: installed.singleOrNull()?.also { chosen = it }

    override suspend fun choose(distributor: PushDistributor) {
        chosen = distributor
    }
}
