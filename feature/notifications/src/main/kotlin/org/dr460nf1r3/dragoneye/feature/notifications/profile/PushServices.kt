package org.dr460nf1r3.dragoneye.feature.notifications.profile

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.feature.notifications.PushSettingsListener
import javax.inject.Inject

/** What the phone has for the push, and who must know about a change. */
class PushServices
    @Inject
    constructor(
        transports: Set<@JvmSuppressWildcards PushTransport>,
        private val distributors: PushDistributors,
        private val listener: PushSettingsListener,
    ) {
        internal val ways: Set<PushWay> = transports.map { it.way }.toSet()

        internal suspend fun distributors(): Distributors =
            Distributors(installed = distributors.installed(), current = distributors.current())

        internal suspend fun choose(distributor: PushDistributor) {
            distributors.choose(distributor)
            register()
        }

        internal fun register() {
            listener.onChanged()
        }
    }
