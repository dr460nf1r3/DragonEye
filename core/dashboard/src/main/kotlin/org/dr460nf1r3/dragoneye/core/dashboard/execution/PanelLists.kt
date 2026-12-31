package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.dashboard.AlertListing
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.FeedReader
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.plain
import org.dr460nf1r3.dragoneye.core.dashboard.links.LinkAddresses
import org.dr460nf1r3.dragoneye.core.dashboard.links.startWith
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Reads the rows of the list panels, each type from its own source. */
internal class PanelLists
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val alerts: AlertListing,
        private val annotations: AnnotationSource,
        private val feeds: FeedReader,
        private val profiles: ProfileStore,
        private val recent: RecentDashboardStore,
    ) {
        /** Null for a type that has no rows. */
        suspend fun itemsOf(
            content: PanelContent,
            view: DashboardView,
            values: Interpolation,
            time: Time,
        ): Outcome<PanelItems>? =
            if (content is AlertListContent) {
                alerts.read(
                    profile = view.profile,
                    content =
                        content.copy(
                            name = values.plain(content.name),
                            matchers = values.plain(content.matchers),
                        ),
                    dashboard = view.resolved.dashboard.uid,
                )
            } else if (content is DashboardListContent) {
                dashboards(content, view, values)
            } else if (content is AnnotationListContent) {
                annotations(content = content, view = view, values = values, time = time)
            } else if (content is NewsContent) {
                Outcome.Success(news(content, view))
            } else {
                null
            }

        private suspend fun dashboards(
            content: DashboardListContent,
            view: DashboardView,
            values: Interpolation,
        ): Outcome<PanelItems> {
            val text = values.label(content.query)
            val isSearching = content.hasSearch && content.folder != DashboardListContent.Folder.Outdated
            val hasPlainSearch = isSearching && text.isBlank()
            val hasTextSearch = isSearching && text.isNotBlank()
            val isAllNeeded = content.hasStarred || content.hasRecent || hasPlainSearch
            return search(view, text = "", isNeeded = isAllNeeded).then { all ->
                search(view, text, isNeeded = hasTextSearch).then { found ->
                    val chosen = content.copy(tags = content.tags.map(values::label))
                    val start =
                        startWith(
                            window = view.window.takeIf { content.hasTime },
                            variables = values.variables.takeIf { content.hasVariables },
                        )
                    Outcome.Success(
                        dashboardItemsOf(
                            content = chosen,
                            all = all,
                            found = if (hasTextSearch) found else all,
                            recent = if (content.hasRecent) recentOf(view.profile, all) else emptyList(),
                            start = start,
                        ),
                    )
                }
            }
        }

        // The list of all dashboards has neither a deleted one nor one that the user cannot see.
        private suspend fun recentOf(
            profile: Profile,
            all: List<DashboardSummary>,
        ): List<DashboardSummary> {
            val known = all.associateBy { it.uid }
            return recent.recent(profile).first().mapNotNull { known[it.uid] }
        }

        private suspend fun annotations(
            content: AnnotationListContent,
            view: DashboardView,
            values: Interpolation,
            time: Time,
        ): Outcome<PanelItems> {
            val request =
                AnnotationListRequest(
                    limit = content.limit,
                    tags = content.tags.map(values::plain).filter { it.isNotBlank() },
                    dashboardUid =
                        view.resolved.dashboard.uid
                            .takeIf { content.isOfDashboard },
                    range = time.range.takeIf { content.isInPeriod },
                )
            return annotations.list(view.profile, request).then { found ->
                Outcome.Success(found.toItems(content, view.resolved, time.period))
            }
        }

        private suspend fun search(
            view: DashboardView,
            text: String,
            isNeeded: Boolean,
        ): Outcome<List<DashboardSummary>> =
            if (isNeeded) catalog.search(view.profile, text) else Outcome.Success(emptyList())

        // The profile of the view can be older than the last permission of the user.
        private suspend fun news(
            content: NewsContent,
            view: DashboardView,
        ): NewsItems {
            val profile = profiles.profiles.first().find { it.id == view.profile.id }
            val feed = feeds.read(content.address, profile?.feedHosts.orEmpty())
            val addresses = LinkAddresses(grafanaUrl = view.profile.grafanaUrl, uid = view.resolved.dashboard.uid)
            return NewsItems(
                host = feed.host,
                entries =
                    feed.entries.map { entry ->
                        NewsItems.Entry(
                            title = entry.title,
                            text = entry.text,
                            date = entry.date,
                            target = addresses.targetOf(entry.link).takeIf { it !is ResolvedLink.Target.Refused },
                        )
                    },
                problem = feed.problem,
            )
        }

        /** The [range] of the panel, which can have a period of its own. */
        data class Time(
            val period: QueryPeriod,
            val range: TimeRange,
        )
    }
