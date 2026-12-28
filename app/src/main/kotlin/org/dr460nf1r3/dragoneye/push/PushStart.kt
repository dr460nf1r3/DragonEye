package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.login.SessionEnds
import org.dr460nf1r3.dragoneye.push.notifications.NotificationChannels
import org.dr460nf1r3.dragoneye.push.work.WorkSchedule
import javax.inject.Inject

/** What the notifications need as soon as the process lives, also if a push service or WorkManager started it. */
internal class PushStart
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val channels: NotificationChannels,
        private val schedule: WorkSchedule,
        private val sync: PushSync,
        private val sessionEnds: SessionEnds,
        @param:AppScope private val scope: CoroutineScope,
    ) {
        fun start() {
            scope.launch { profiles.profiles.collect(channels::replaceProfiles) }
            scope.launch { sessionEnds.follow() }
            schedule.start(scope)
            sync.start()
        }
    }
