package org.dr460nf1r3.dragoneye.feature.dashboards.link

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.dashboards.open.OpenDashboard
import javax.inject.Inject

/** Finds what a link to several dashboards leads to. Each screen needs its own. */
internal class LinkSearch
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
    ) {
        private val found = MutableStateFlow<LinkedDashboards?>(null)
        private var search: Job? = null

        /** Null while no such link is open. */
        val linked: StateFlow<LinkedDashboards?> = found.asStateFlow()

        /**
         * Follows a [link] of the [dashboard] with this [uid]. Does nothing for a link that leaves the dashboard,
         * because the screen follows it. Null closes the choice of a link to several dashboards.
         */
        fun CoroutineScope.follow(
            link: ResolvedLink?,
            dashboard: OpenDashboard,
            uid: String,
        ) {
            close()
            val target = link?.target
            val profile = dashboard.shown?.profile
            if (target is ResolvedLink.Target.OneDashboard && target.uid == uid) {
                dashboard.start(target.start)
            } else if (target is ResolvedLink.Target.Dashboards && profile != null) {
                open(profile = profile, title = link.title, target = target, from = uid)
            }
        }

        private fun CoroutineScope.open(
            profile: Profile,
            title: String,
            target: ResolvedLink.Target.Dashboards,
            from: String,
        ) {
            found.value = LinkedDashboards.Loading(title)
            search =
                launch {
                    found.value =
                        when (val answer = catalog.search(profile, text = "")) {
                            is Outcome.Failure -> {
                                LinkedDashboards.Failed(title, answer.error)
                            }

                            is Outcome.Success -> {
                                val linked =
                                    answer.value
                                        .filter { it.uid != from && it.tags.containsAll(target.tags) }
                                        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
                                LinkedDashboards.Found(title = title, dashboards = linked, start = target.start)
                            }
                        }
                }
        }

        private fun close() {
            search?.cancel()
            found.value = null
        }
    }
