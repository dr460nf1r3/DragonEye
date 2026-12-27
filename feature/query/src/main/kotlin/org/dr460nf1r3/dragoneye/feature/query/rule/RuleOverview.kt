package org.dr460nf1r3.dragoneye.feature.query.rule

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleCounts
import org.dr460nf1r3.dragoneye.core.query.rule.RuleFilter
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import org.dr460nf1r3.dragoneye.core.query.rule.accepts
import org.dr460nf1r3.dragoneye.core.query.rule.counts
import org.dr460nf1r3.dragoneye.feature.query.target.listing.uniqueIds

/** The rules that pass the [filter]. The [counts] are those of all rules. */
@Immutable
internal data class RuleOverview(
    val filter: RuleFilter,
    val counts: RuleCounts,
    val groups: List<Group>,
    /** All rules by their id, so an open rule stays open when the filter does not accept it any longer. */
    val rules: Map<String, Item>,
) {
    data class Group(
        val name: String,
        val file: String,
        val items: List<Item>,
    )

    data class Item(
        val id: String,
        val rule: Rule,
        val group: RuleGroup,
    )
}

internal fun List<RuleGroup>.overview(filter: RuleFilter): RuleOverview =
    map { it.withIds() }.let { all ->
        RuleOverview(
            filter = filter,
            counts = counts(),
            groups =
                all
                    .map { group -> group.copy(items = group.items.filter { filter.accepts(it.rule) }) }
                    .filter { it.items.isNotEmpty() },
            rules = all.flatMap { it.items }.associateBy { it.id },
        )
    }

private fun RuleGroup.withIds(): RuleOverview.Group {
    val ids = rules.uniqueIds { "$file/$name/${it.name}" }
    return RuleOverview.Group(name, file, ids.zip(rules) { id, rule -> RuleOverview.Item(id, rule, group = this) })
}
