package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * The dashboards that the user opened last, for each profile. They belong to the owner of the profile, so nobody else
 * gets them. Without an owner nothing is read or written.
 *
 * Grafana can delete a dashboard or take the right to it, and the store does not know this. Show only the ones that are
 * in the list of all dashboards.
 */
public interface RecentDashboardStore {
    /** The newest one first. */
    public fun recent(profile: Profile): Flow<List<RecentDashboard>>

    /** Drops the oldest one when a profile has more than [LIMIT] of them. */
    public suspend fun add(
        profile: Profile,
        dashboard: RecentDashboard,
    )

    public suspend fun clear(profile: Profile)

    public companion object {
        /** More than a screen shows, because a part of them can have a star or be deleted. */
        public const val LIMIT: Int = 50
    }
}

/** This list with the [dashboard] as the newest one. */
public fun List<RecentDashboard>.withNewest(dashboard: RecentDashboard): List<RecentDashboard> =
    (listOf(dashboard) + filterNot { it.uid == dashboard.uid }).take(RecentDashboardStore.LIMIT)
