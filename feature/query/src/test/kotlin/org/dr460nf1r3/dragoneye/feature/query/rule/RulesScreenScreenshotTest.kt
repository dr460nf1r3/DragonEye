package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.foundation.layout.PaddingValues
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleFilter
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.ui.feed.FeedState
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.query.listing.LISTED_AT
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class RulesScreenScreenshotTest {
    private val firing =
        alerting("DiskFull", Rule.State.FIRING).run {
            copy(alerts = alerts + activeAlert(name, host = "web-2:9100"))
        }
    private val failing = recording("instance:node_cpu_utilisation:rate5m").failing()
    private val groups =
        listOf(
            ruleGroup(
                name = "node.rules",
                file = "/etc/prometheus/rules/node.yml",
                rules =
                    listOf(
                        firing,
                        alerting("DiskFull", Rule.State.PENDING, severity = "warning"),
                        alerting("NodeDown"),
                        failing,
                    ),
            ),
            ruleGroup(
                name = "node.rules",
                file = "/etc/prometheus/rules/a-very-long-folder-name/database.yml",
                rules = listOf(recording("job:up")),
            ),
        )

    @Test
    fun rules() = screen("Rules", listing())

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Rules_dark", listing())

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("Rules_large_font", listing())

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("Rules_wide", listing())

    @Test
    @Config(qualifiers = WIDE)
    fun wideChosen() =
        picture("Rules_wide_chosen") {
            val loaded = listing()
            RulePanes(
                loaded = loaded,
                time = ShownTime(LISTED_AT, ZoneOffset.UTC),
                chosen =
                    loaded.content.rules.keys
                        .elementAt(1),
                onChoose = {},
                actions = RuleActions(),
                insets = PaddingValues(),
            )
        }

    @Test
    fun filtered() {
        val filter = RuleFilter(health = setOf(Rule.Health.ERROR))
        screen("Rules_filtered", listing(filter = filter).copy(problem = StackError.Unreachable))
    }

    @Test
    fun empty() = screen("Rules_empty", listing(emptyList()))

    @Test
    fun error() = screen("Rules_error", FeedState.Failed(StackError.Forbidden(reason = null)))

    @Test
    fun firing() = detail("Rule_firing", firing)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun firingDark() = detail("Rule_firing_dark", firing)

    @Test
    @Config(fontScale = 2f)
    fun firingLargeFont() = detail("Rule_firing_large_font", firing)

    @Test
    @Config(qualifiers = "w400dp-h1700dp-notnight-xhdpi")
    fun alerts() = detail("Rule_alerts", firing)

    @Test
    fun failing() = detail("Rule_failing", failing)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun failingDark() = detail("Rule_failing_dark", failing)

    private fun listing(
        of: List<RuleGroup> = groups,
        filter: RuleFilter = RuleFilter(),
    ) = FeedState.Loaded(of.overview(filter), DataTime(LISTED_AT))

    private fun screen(
        name: String,
        state: FeedState<RuleOverview>,
    ) = picture(name) { AtTime(LISTED_AT) { RulesScreen(state, ZoneOffset.UTC, RuleActions()) } }

    private fun detail(
        name: String,
        rule: Rule,
    ) = picture(name) {
        val item = RuleOverview.Item(id = name, rule = rule, group = groups.first())
        RuleDetail(
            item = item,
            time = ShownTime(LISTED_AT, ZoneOffset.UTC),
            actions = RuleActions(),
            onClose = {},
        )
    }
}
