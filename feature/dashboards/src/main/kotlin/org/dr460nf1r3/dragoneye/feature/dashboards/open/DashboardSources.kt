package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.FeedPermissions
import org.dr460nf1r3.dragoneye.core.dashboard.GrafanaFiles
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.SharedFiles
import org.dr460nf1r3.dragoneye.core.model.StackError
import javax.inject.Inject

/**
 * What the panels need besides the results of their queries: the files of the diagrams, the feeds of the news, and the
 * files for other apps.
 */
internal class DashboardSources
    @Inject
    constructor(
        private val files: GrafanaFiles,
        private val feeds: FeedPermissions,
        private val shares: SharedFiles,
    ) {
        /** The files of the Grafana that the [dashboard] comes from. */
        fun filesOf(dashboard: OpenDashboard): PanelFiles =
            object : PanelFiles {
                override suspend fun text(path: String) = ofProfile { files.text(it, path) }

                override suspend fun image(path: String) = ofProfile { files.image(it, path) }

                private suspend fun <T> ofProfile(read: suspend (Profile) -> Outcome<T>): Outcome<T> =
                    dashboard.loaded?.let { read(it.profile) } ?: Outcome.Failure(StackError.NotFound)
            }

        /** Writes the [file] with data of the [dashboard], and gives the address for another app. */
        suspend fun save(
            dashboard: OpenDashboard,
            file: SharedFile,
        ): Outcome<String> =
            dashboard.loaded?.let { shares.save(it.profile, file) } ?: Outcome.Failure(StackError.StorageFailed)

        /** The news panels of the [profile] can ask the [host] from now on. */
        suspend fun permitFeed(
            profile: Profile,
            host: String,
        ) = feeds.add(profile.id, host)
    }
