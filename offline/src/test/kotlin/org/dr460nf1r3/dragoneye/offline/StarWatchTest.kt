package org.dr460nf1r3.dragoneye.offline

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.kept.DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.junit.Assert.assertEquals
import org.junit.Test

class StarWatchTest {
    private val store = FakeOfflineStore()
    private val kept = FakeKeptStore()
    private val watch = StarWatch(store, kept, FakeProfileOwners())

    @Test
    fun `the list decides if the profile has a star`() =
        runTest {
            watch.onDashboards(HOME, listOf(summary("a", isStarred = false), summary("b")))
            assertEquals(true, hasStars())

            watch.onDashboards(HOME, listOf(summary("a", isStarred = false)))
            assertEquals(false, hasStars())
        }

    @Test
    fun `only the last star ends the refresh`() =
        runTest {
            watch.onStar(HOME, "a", isStarred = true)
            assertEquals(true, hasStars())

            keepList("a", "b")
            watch.onStar(HOME, "a", isStarred = false)
            assertEquals(true, hasStars())

            keepList("b")
            watch.onStar(HOME, "b", isStarred = false)
            assertEquals(false, hasStars())
        }

    private suspend fun keepList(vararg starred: String) {
        val list = Dated(starred.map { summary(it) }, NOW)
        kept.write(HOME, KeptEntry(KEPT_DASHBOARD_LIST, DASHBOARD_LIST, list))
    }

    private suspend fun hasStars() = store.state(HOME.id).first().hasStars
}
