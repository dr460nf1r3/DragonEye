package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gives each complete list and each new star to the [observers]. A failure changes nothing for them. */
public class ObservedDashboardCatalog(
    private val catalog: DashboardCatalog,
    private val observers: Set<DashboardObserver>,
) : DashboardCatalog by catalog {
    override suspend fun search(
        profile: Profile,
        text: String,
    ): Outcome<List<DashboardSummary>> =
        catalog.search(profile, text).also { answer ->
            if (answer is Outcome.Success && text.isEmpty()) {
                observers.forEach { it.onDashboards(profile.id, answer.value) }
            }
        }

    override suspend fun setStarred(
        profile: Profile,
        uid: String,
        isStarred: Boolean,
    ): Outcome<Unit> =
        catalog.setStarred(profile, uid, isStarred).also { answer ->
            if (answer is Outcome.Success) observers.forEach { it.onStar(profile.id, uid, isStarred) }
        }
}
