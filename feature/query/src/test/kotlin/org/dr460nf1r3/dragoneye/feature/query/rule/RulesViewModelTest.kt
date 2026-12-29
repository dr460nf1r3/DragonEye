package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleFilter
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.feature.query.navigation.RulesKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRuleSource
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Rule as TestRule

class RulesViewModelTest {
    @get:TestRule
    val main = MainDispatcher()

    private val source =
        FakeRuleSource().apply {
            groups +=
                ruleGroup(
                    name = "node",
                    file = "node.yml",
                    rules =
                        listOf(
                            alerting("DiskFull", Rule.State.FIRING),
                            alerting("NodeDown"),
                            recording("instance:cpu:rate5m").failing(),
                        ),
                )
        }

    @Test
    fun `the key gives the first search and the first health`() =
        runTest {
            assertEquals(listOf("DiskFull"), shown(RulesKey(search = "DiskFull")).names())
            assertEquals(listOf("instance:cpu:rate5m"), shown(RulesKey(health = Rule.Health.ERROR)).names())
        }

    @Test
    fun `states, health and search change the list, and one call removes all of them`() =
        runTest {
            val viewModel = shown()
            viewModel.toggle(Rule.State.FIRING)
            viewModel.toggle(Rule.State.INACTIVE)
            runCurrent()
            assertEquals(listOf("DiskFull", "NodeDown"), viewModel.names())

            viewModel.search("down")
            runCurrent()
            assertEquals(listOf("NodeDown"), viewModel.names())

            viewModel.toggle(Rule.Health.ERROR)
            runCurrent()
            assertEquals(emptyList<String>(), viewModel.names())

            viewModel.clearFilter()
            runCurrent()
            assertEquals(RuleFilter(), viewModel.loaded().content.filter)
        }

    @Test
    fun `the filter survives the end of the process`() =
        runTest {
            val saved = SavedStateHandle()
            shown(RulesKey(search = "Disk"), saved).run {
                search("")
                toggle(Rule.State.PENDING)
                toggle(Rule.Health.OK)
            }
            val again = shown(RulesKey(search = "Disk"), saved)

            assertEquals(
                RuleFilter(states = setOf(Rule.State.PENDING), health = setOf(Rule.Health.OK)),
                again.loaded().content.filter,
            )
        }

    @Test
    fun `an error keeps the old rules, and a refresh brings the new ones`() =
        runTest {
            val viewModel = shown()
            source.error = StackError.Unreachable
            viewModel.refresh()
            runCurrent()
            assertEquals(StackError.Unreachable, viewModel.loaded().problem)
            assertEquals(3, viewModel.names().size)

            source.error = null
            source.groups.clear()
            viewModel.refresh()
            runCurrent()
            assertEquals(null, viewModel.loaded().problem)
            assertEquals(emptyList<String>(), viewModel.names())
        }

    private fun TestScope.shown(
        key: RulesKey = RulesKey(),
        saved: SavedStateHandle = SavedStateHandle(),
    ): RulesViewModel {
        val viewModel =
            RulesViewModel(
                key = key,
                saved = saved,
                own = FakeProfileStore(SAMPLE_PROFILE).own(),
                source = source,
                conditions = feedConditions(MovedClock()),
            )
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    private fun RulesViewModel.loaded() = state.value as FeedState.Loaded<RuleOverview>

    private fun RulesViewModel.names() = loaded().content.groups.flatMap { group -> group.items.map { it.rule.name } }
}
