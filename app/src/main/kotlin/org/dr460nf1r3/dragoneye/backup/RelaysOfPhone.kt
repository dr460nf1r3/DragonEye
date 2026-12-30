package org.dr460nf1r3.dragoneye.backup

import dagger.Lazy
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.backup.RelayMembership
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.push.PushSync
import org.dr460nf1r3.dragoneye.push.RelayExit
import javax.inject.Inject

/**
 * All profiles leave at the same time, because each relay that is down would add its own wait. The repair at the start
 * needs no relay, so it does not create the push.
 */
internal class RelaysOfPhone
    @Inject
    constructor(
        private val exit: Lazy<RelayExit>,
        private val sync: Lazy<PushSync>,
    ) : RelayMembership {
        override suspend fun leave(profiles: List<Profile>) =
            coroutineScope { profiles.forEach { profile -> launch { exit.get().leave(profile) } } }

        override fun renew() = sync.get().onChanged()
    }
