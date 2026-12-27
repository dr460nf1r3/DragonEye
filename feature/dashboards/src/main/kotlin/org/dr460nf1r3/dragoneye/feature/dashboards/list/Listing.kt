package org.dr460nf1r3.dragoneye.feature.dashboards.list

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What the server gave, before the filter and the stars of the user. */
internal sealed interface Listing {
    /** Null if the listing has no dashboards. */
    val profile: Profile?

    data object Loading : Listing {
        override val profile = null
    }

    data object NoProfile : Listing {
        override val profile = null
    }

    data class Failed(
        val error: StackError,
    ) : Listing {
        override val profile = null
    }

    data class Kept(
        override val profile: Profile,
        val error: StackError,
        val dashboards: List<KeptDashboard>,
        val isRefreshing: Boolean = false,
    ) : Listing

    data class Found(
        override val profile: Profile,
        val dashboards: List<DashboardSummary>,
        val isRefreshing: Boolean = false,
        val problem: StackError? = null,
    ) : Listing
}

internal fun Listing.refreshing(): Listing =
    when (this) {
        is Listing.Found -> copy(isRefreshing = true)
        is Listing.Kept -> copy(isRefreshing = true)
        is Listing.Failed, Listing.Loading, Listing.NoProfile -> Listing.Loading
    }

internal fun Listing.toState(
    text: String,
    problem: StackError?,
    stars: Map<String, Boolean>,
): DashboardListState =
    when (this) {
        Listing.Loading -> {
            DashboardListState.Loading
        }

        Listing.NoProfile -> {
            DashboardListState.NoProfile
        }

        is Listing.Failed -> {
            DashboardListState.Failed(error)
        }

        is Listing.Kept -> {
            DashboardListState.Offline(error, dashboards, isRefreshing)
        }

        is Listing.Found -> {
            val shown =
                dashboards
                    .map { it.copy(isStarred = stars[it.uid] ?: it.isStarred) }
                    .filter { it.matches(text) }
            DashboardListState.Content(
                starred = shown.starredFirst(),
                folders = shown.inFolders(),
                isFiltered = text.isNotBlank(),
                isRefreshing = isRefreshing,
                problem = problem ?: this.problem,
            )
        }
    }
