package org.dr460nf1r3.dragoneye.feature.notifications.profile

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.feature.notifications.PushSettingsListener
import javax.inject.Inject

/** What the phone has for the push, and who must know about a change. */
internal class PushServices
    @Inject
    constructor(
        transports: Set<@JvmSuppressWildcards PushTransport>,
        private val distributors: PushDistributors,
        private val listener: PushSettingsListener,
    ) {
        val ways: Set<PushWay> = transports.map { it.way }.toSet()

        suspend fun distributors(): Distributors =
            Distributors(installed = distributors.installed(), current = distributors.current())

        suspend fun choose(distributor: PushDistributor) {
            distributors.choose(distributor)
            register()
        }

        fun register() {
            listener.onChanged()
        }
    }
