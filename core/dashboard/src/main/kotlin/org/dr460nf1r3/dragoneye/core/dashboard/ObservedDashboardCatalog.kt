package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.isDenial

/**
 * Gives each complete list, each new star and each refusal to the [observers]. Another failure changes nothing for
 * them.
 */
public class ObservedDashboardCatalog(
    private val catalog: DashboardCatalog,
    private val observers: Set<DashboardObserver>,
) : DashboardCatalog by catalog {
    override suspend fun search(
        profile: Profile,
        text: String,
    ): Outcome<List<DashboardSummary>> =
        catalog.search(profile, text).also { answer ->
            if (text.isEmpty()) {
                if (answer is Outcome.Success) observers.forEach { it.onDashboards(profile, answer.value) }
                tellRefusal(profile, uid = null, answer = answer)
            }
        }

    override suspend fun load(
        profile: Profile,
        uid: String,
    ): Outcome<Dashboard> = catalog.load(profile, uid).also { tellRefusal(profile, uid, it) }

    private suspend fun tellRefusal(
        profile: Profile,
        uid: String?,
        answer: Outcome<*>,
    ) {
        if (answer is Outcome.Failure && answer.error.isDenial) observers.forEach { it.onRefusal(profile, uid) }
    }

    override suspend fun setStarred(
        profile: Profile,
        uid: String,
        isStarred: Boolean,
    ): Outcome<Unit> =
        catalog.setStarred(profile, uid, isStarred).also { answer ->
            if (answer is Outcome.Success) observers.forEach { it.onStar(profile, uid, isStarred) }
        }
}
