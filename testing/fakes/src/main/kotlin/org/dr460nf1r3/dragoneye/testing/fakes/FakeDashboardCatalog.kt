package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

class FakeDashboardCatalog : DashboardCatalog {
    val summaries = mutableListOf<DashboardSummary>()
    val dashboards = mutableListOf<Dashboard>()
    val sources = mutableListOf<DataSource>()

    /** Each call fails with this error until the test sets it to null. */
    var error: StackError? = null

    /** Runs before each answer of [dataSources]. */
    var whileListing: suspend () -> Unit = {}

    override suspend fun search(
        profile: Profile,
        text: String,
    ): Outcome<List<DashboardSummary>> = answer { summaries.filter { it.title.contains(text, ignoreCase = true) } }

    override suspend fun load(
        profile: Profile,
        uid: String,
    ): Outcome<Dashboard> =
        when (val found = answer { dashboards.find { it.uid == uid } }) {
            is Outcome.Failure -> found
            is Outcome.Success -> found.value?.let { Outcome.Success(it) } ?: Outcome.Failure(StackError.NotFound)
        }

    override suspend fun setStarred(
        profile: Profile,
        uid: String,
        isStarred: Boolean,
    ): Outcome<Unit> =
        answer {
            summaries.replaceAll { if (it.uid == uid) it.copy(isStarred = isStarred) else it }
            dashboards.replaceAll { if (it.uid == uid) it.copy(isStarred = isStarred) else it }
        }

    override suspend fun dataSources(profile: Profile): Outcome<List<DataSource>> {
        whileListing()
        return answer { sources.toList() }
    }

    private fun <T> answer(value: () -> T): Outcome<T> = error?.let { Outcome.Failure(it) } ?: Outcome.Success(value())
}
