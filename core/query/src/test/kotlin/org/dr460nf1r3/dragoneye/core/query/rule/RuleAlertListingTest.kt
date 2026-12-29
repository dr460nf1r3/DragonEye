package org.dr460nf1r3.dragoneye.core.query.rule

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems.Unread.Kind
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Origin
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRuleSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleAlertListingTest {
    private val source = FakeRuleSource()

    @Test
    fun `the rules of the profile are complete only if the panel asks for no others`() =
        runTest {
            source.groups += group("one", TARGET_DOWN)
            val own = Origin.Source(name = "Prometheus", uid = SAMPLE_PROFILE.prometheusUid)

            assertEquals(1 to null, read(own).run { count to unread })
            assertEquals(1 to Unread(Kind.ALSO_GRAFANA), read(Origin.Any).run { count to unread })
        }

    @Test
    fun `rules that the app does not read are not an empty list`() =
        runTest {
            source.error = StackError.Unreachable

            assertEquals(Unread(Kind.GRAFANA), read(Origin.Grafana).unread)
            assertEquals(Unread(Kind.FOLDER, "Linux"), read(Origin.Folder("Linux")).unread)
            assertEquals(Unread(Kind.SOURCE, "Loki"), read(Origin.Source(name = "Loki", uid = "loki")).unread)
        }

    @Test
    fun `a filter with only the states of Grafana says so`() =
        runTest {
            source.groups += group("one", TARGET_DOWN)

            val items = read(AlertListContent(states = emptySet()))

            assertEquals(AlertItems(sections = emptyList(), count = 0, unread = Unread(Kind.STATES)), items)
        }

    @Test
    fun `the number includes the rules above the limit`() =
        runTest {
            source.groups += group("one", TARGET_DOWN, DISK_FULL)

            val items = read(AlertListContent(limit = 1))

            assertEquals(2 to 1, items.count to items.sections.sumOf { it.rows.size })
        }

    @Test
    fun `an error of Prometheus is an error of the panel`() =
        runTest {
            source.error = StackError.Unreachable

            val answer = RuleAlertListing(source).read(SAMPLE_PROFILE, AlertListContent(), dashboard = "node")

            assertEquals(Outcome.Failure(StackError.Unreachable), answer)
        }

    private suspend fun read(origin: Origin) = read(AlertListContent(origin = origin))

    private suspend fun read(content: AlertListContent): AlertItems =
        (RuleAlertListing(source).read(SAMPLE_PROFILE, content, dashboard = "node") as Outcome.Success).value
}
