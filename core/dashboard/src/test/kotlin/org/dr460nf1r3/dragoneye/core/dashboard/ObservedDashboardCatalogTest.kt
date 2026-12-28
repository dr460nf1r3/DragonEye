package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class ObservedDashboardCatalogTest {
    private val server = FakeDashboardCatalog()
    private val seen = mutableListOf<String>()
    private val observer =
        object : DashboardObserver {
            override suspend fun onDashboards(
                profile: ProfileId,
                dashboards: List<DashboardSummary>,
            ) {
                seen += "all: ${dashboards.joinToString { it.uid }}"
            }

            override suspend fun onStar(
                profile: ProfileId,
                uid: String,
                isStarred: Boolean,
            ) {
                seen += "$uid: $isStarred"
            }
        }
    private val catalog = ObservedDashboardCatalog(server, setOf(observer))

    @Test
    fun `gives the complete list and the stars that Grafana accepted`() =
        runTest {
            server.summaries +=
                listOf("node", "disk").map {
                    DashboardSummary(uid = it, title = it, folder = null, tags = emptyList(), isStarred = false)
                }

            catalog.search(SAMPLE_PROFILE, "")
            catalog.search(SAMPLE_PROFILE, "node")
            catalog.setStarred(SAMPLE_PROFILE, "node", isStarred = true)
            server.error = StackError.Unreachable
            catalog.search(SAMPLE_PROFILE, "")
            catalog.setStarred(SAMPLE_PROFILE, "node", isStarred = false)

            assertEquals(listOf("all: node, disk", "node: true"), seen)
        }
}
