package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/** The servers of news feeds that the user permitted. Each profile has its own. */
internal class FeedPermissions
    @Inject
    constructor(
        private val profiles: ProfileStore,
    ) {
        suspend fun add(
            id: ProfileId,
            host: String,
        ) {
            val profile = profiles.profiles.first().find { it.id == id } ?: return
            profiles.save(profile.copy(feedHosts = profile.feedHosts + host))
        }
    }
