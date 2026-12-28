package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/** The servers of news feeds that the user permitted. Each profile has its own. */
public class FeedPermissions
    @Inject
    constructor(
        private val profiles: ProfileStore,
    ) {
        public suspend fun add(
            id: ProfileId,
            host: String,
        ) {
            profiles.update(id) { it.copy(feedHosts = it.feedHosts + host) }
        }
    }
